import csv
import random
import unittest
from pathlib import Path
from algorithms import (assign_characters, change_health, next_fate, next_alive,
                        extreme_health, boom, winner_seat)


def evaluate(row):
    op = row['operation']
    h = [int(x) for x in row['health'].split(',')]
    seat, a, b = (int(row[k]) for k in ('seat', 'a', 'b'))
    if op == 'HEALTH':
        return str(change_health(h[seat], a))
    if op == 'FATE':
        fate, triggered = next_fate(a)
        return '{},{}'.format(fate, str(triggered).lower())
    if op == 'NEXT':
        return str(next_alive(h, seat, a))
    if op in ('MAX', 'MIN'):
        result = extreme_health(h, seat, op == 'MAX')
    elif op == 'WINNER':
        result = winner_seat(h)
    elif op in ('BOOM', 'RONIN'):
        values, cards = boom(h, seat, op == 'RONIN', a, b)
        return ','.join(map(str, values)) + ';' + str(cards)
    else:
        raise ValueError(op)
    return 'none' if result is None else str(result)


class AlgorithmsTests(unittest.TestCase):
    def test_shared_scenarios(self):
        with (Path(__file__).parent / 'scenarios.tsv').open(encoding='utf-8', newline='') as file:
            for row in csv.DictReader(file, delimiter='\t'):
                with self.subTest(case=row['id']):
                    self.assertEqual(row['expected'], evaluate(row))

    def test_assignment(self):
        available = list(range(10))
        for count in range(3, 9):
            for seed in range(20):
                selected = assign_characters(available, count, random.Random(seed))
                self.assertEqual(count, len(selected))
                self.assertEqual(count, len(set(selected)))
                self.assertTrue(set(selected).issubset(available))
                self.assertEqual(list(range(10)), available)

    def test_mixed_assignment(self):
        available = list(range(10))
        for count in range(3, 9):
            for seed in range(20):
                choices = [None] * count
                choices[1], choices[-1] = 4, 7
                selected = assign_characters(available, count, random.Random(seed), choices)
                self.assertEqual((4, 7), (selected[1], selected[-1]))
                self.assertEqual(count, len(set(selected)))
                self.assertTrue(set(selected).issubset(available))
                self.assertEqual(list(range(10)), available)
        self.assertEqual([4, 2, 7], assign_characters(available, 3, character_ids=[4, 2, 7]))

    def test_invalid_choices(self):
        for choices in ([1, 1, None], [100, None, None], [1, None], [None] * 4):
            with self.assertRaises(ValueError):
                assign_characters(list(range(10)), 3, character_ids=choices)

    def test_invalid_count(self):
        for count in (0, 2, 9):
            with self.assertRaises(ValueError):
                assign_characters(list(range(10)), count)
        with self.assertRaises(ValueError):
            assign_characters([1, 2], 3)

    def test_invalid_boom(self):
        for seat, heal, loss in ((0, -1, 2), (0, 1, 21), (1, 1, 2), (3, 1, 2)):
            with self.assertRaises(ValueError):
                boom([20, 0, 20], seat, healing=heal, reduction=loss)

    def test_input_not_changed(self):
        h = [10, 20, 20]
        boom(h, 0, True)
        self.assertEqual([10, 20, 20], h)

    def test_default_boom(self):
        self.assertEqual(([11, 18, 18], 7), boom([10, 20, 20], 0))
        self.assertEqual(([11, 15, 20], 4), boom([10, 20, 20], 0, True))


if __name__ == '__main__':
    unittest.main()
