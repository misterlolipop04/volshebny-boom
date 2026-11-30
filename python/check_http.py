"""Проверка работающего приложения через HTTP. Создаёт и удаляет две тестовые партии."""
import argparse
import http.cookiejar
import json
import urllib.error
import urllib.request


def browser():
    return urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))


def request(client, base, path, method='GET', data=None, expected=200):
    body = None if data is None else json.dumps(data).encode('utf-8')
    req = urllib.request.Request(base + '/api' + path, body,
                                 {'Content-Type': 'application/json'}, method=method)
    try:
        with client.open(req, timeout=10) as response:
            status, headers, raw = response.status, response.headers, response.read()
    except urllib.error.HTTPError as error:
        status, headers, raw = error.code, error.headers, error.read()
    if status != expected:
        raise AssertionError('{} {}: expected {}, got {}: {}'.format(method, path, expected, status, raw))
    return (json.loads(raw) if raw else None), headers


def check(base):
    a, b = browser(), browser()
    game_a = game_b = None
    try:
        initial, headers = request(a, base, '/games')
        cookie = headers.get('Set-Cookie', '').lower()
        assert 'boom_owner=' in cookie and 'httponly' in cookie and 'samesite=strict' in cookie
        assert 'no-store' in headers.get('Cache-Control', '')
        assert initial == []
        assert request(b, base, '/games')[0] == []
        print('PASS: independent cookies and empty lists')
        names = ['Test A1', 'Test A2', 'Test A3']
        for choices in (['bard', 'bard', None], ['unknown', None, None], ['bard']):
            request(a, base, '/games', 'POST', {'names': names, 'characterIds': choices}, 400)
        assert request(a, base, '/games')[0] == []
        game_a, _ = request(a, base, '/games', 'POST', {'names': names, 'firstSeat': 0, 'characterIds': ['bard', None, 'ronin']}, 201)
        game_b, _ = request(b, base, '/games', 'POST', {'names': ['Test B1', 'Test B2', 'Test B3'], 'firstSeat': 0}, 201)
        path_a = '/games/' + game_a['id']
        path_b = '/games/' + game_b['id']
        assert len({p['character']['id'] for p in game_a['players']}) == 3
        assert game_a['players'][0]['character']['id'] == 'bard'
        assert game_a['players'][2]['character']['id'] == 'ronin'
        assert all(p['health'] == 20 and 'skills' not in p for p in game_a['players'])
        assert 'ownerHash' not in game_a and 'owner_hash' not in game_a
        assert [g['id'] for g in request(a, base, '/games')[0]] == [game_a['id']]
        assert [g['id'] for g in request(b, base, '/games')[0]] == [game_b['id']]
        print('PASS: creation, character uniqueness and private lists')
        request(b, base, path_a, expected=404)
        request(b, base, path_a + '/actions', 'POST', {'type':'HEALTH','seat':0,'amount':-2}, 404)
        request(b, base, path_a, 'DELETE', expected=404)
        request(a, base, path_b, expected=404)
        assert request(a, base, path_a)[0]['players'][0]['health'] == 20
        print('PASS: foreign read, update and delete rejected')
        result, _ = request(a, base, path_a + '/actions', 'POST', {'type':'HEALTH','seat':0,'amount':-2})
        assert result['game']['players'][0]['health'] == 18
        assert request(a, base, path_a)[0]['players'][0]['health'] == 18
        result, _ = request(a, base, path_a + '/actions', 'POST', {'type':'HEALTH','seat':0,'amount':100})
        assert result['game']['players'][0]['health'] == 20
        for i in range(3):
            result, _ = request(a, base, path_a + '/actions', 'POST', {'type':'FATE'})
            assert result['game']['fate'] == [2,3,1][i]
            assert result['fateTriggered'] == (i == 2)
        result, _ = request(a, base, path_a + '/actions', 'POST', {'type':'REVERSE'})
        assert result['game']['direction'] == -1
        result, _ = request(a, base, path_a + '/actions', 'POST', {'type':'NEXT'})
        assert result['game']['currentSeat'] == 2
        print('PASS: health, fate, turns and persistence')
        request(a, base, '/games', 'POST', {'names':['A','B']}, 400)
        print('PASS: invalid input rejected')
    finally:
        for client, game in [(a,game_a),(b,game_b)]:
            if game is not None:
                request(client, base, '/games/' + game['id'], 'DELETE', expected=204)
    assert request(a, base, '/games')[0] == [] and request(b, base, '/games')[0] == []
    print('PASS: cleanup; all HTTP checks passed')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--url', default='http://localhost:8082')
    check(parser.parse_args().url.rstrip('/'))
