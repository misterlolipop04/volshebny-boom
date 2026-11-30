"""Процедурная реализация основных алгоритмов GameEngine (Java)."""
import random


def assign_characters(available, count, rng=None, character_ids=None):
    """Назначает выбранные идентификаторы; None означает случайный выбор."""
    if not 3 <= count <= 8 or count > len(available):
        raise ValueError('Количество игроков должно быть от 3 до 8.')
    if character_ids is not None and len(character_ids) != count:
        raise ValueError('Количество выбранных персонажей не совпадает с количеством игроков.')
    remaining = dict.fromkeys(available)
    if len(remaining) < count:
        raise ValueError('Недостаточно уникальных персонажей.')
    selected = [None] * count
    for i, character in enumerate(character_ids if character_ids is not None else selected):
        if character is None:
            continue
        if character not in remaining:
            raise ValueError('Неизвестный или повторно выбранный персонаж.')
        del remaining[character]
        selected[i] = character
    shuffled = list(remaining)
    (rng if rng is not None else random).shuffle(shuffled)
    candidates = iter(shuffled)
    return [next(candidates) if character is None else character for character in selected]


def change_health(health, delta):
    return min(20, max(0, health + delta))


def next_fate(value):
    return (1, True) if value == 3 else (value + 1, False)


def next_alive(health, current, direction):
    for step in range(1, len(health) + 1):
        index = (current + step * direction) % len(health)
        if health[index] > 0:
            return index
    return -1


def extreme_health(health, seat, maximum=True):
    """Места обходятся вправо независимо от текущего направления игры."""
    best = None
    for step in range(1, len(health)):
        index = (seat + step) % len(health)
        if health[index] > 0 and (best is None or
                (health[index] > health[best] if maximum else health[index] < health[best])):
            best = index
    return best


def boom(health, seat, ronin=False, healing=1, reduction=None):
    if not 0 <= seat < len(health) or health[seat] <= 0:
        raise ValueError('Игрок не может совершить БУМ.')
    reduction = (5 if ronin else 2) if reduction is None else reduction
    if not 0 <= healing <= 20 or not 0 <= reduction <= 20:
        raise ValueError('Допустимое значение: от 0 до 20.')
    result = list(health)
    result[seat] = change_health(health[seat], healing)
    if ronin:
        target = extreme_health(health, seat)
        if target is not None:
            result[target] = change_health(health[target], -reduction)
    else:
        for index, value in enumerate(health):
            if index != seat and value > 0:
                result[index] = change_health(value, -reduction)
    return result, 4 if ronin else 7


def winner_seat(health):
    alive = [index for index, value in enumerate(health) if value > 0]
    return alive[0] if len(alive) == 1 else None
