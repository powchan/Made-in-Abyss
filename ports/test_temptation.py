"""Check the attribute factory boundary used by vanilla TemptGoal."""
import unittest
from prepare import java_sources


class TemptationTests(unittest.TestCase):
    @staticmethod
    def adapted(game, loader):
        return {path.stem: source for path, source in java_sources(game, loader)
                if path.stem in ('Fauna', 'Species', 'Resident', 'LeafearEntity')}

    def test_before_tempt_range(self):
        for loader in ('fabric', 'forge'):
            with self.subTest(loader=loader):
                old = self.adapted('1.21.1', loader)
                for name in ('Fauna', 'Species'):
                    self.assertIn('MobEntity.createMobAttributes()', old[name])
                    self.assertNotIn('AnimalEntity.createAnimalAttributes()', old[name])

    def test_registered_animals(self):
        for game, loaders in (('1.21.2', ('fabric',)),
                              ('1.21.3', ('fabric', 'forge')),
                              ('1.21.4', ('fabric', 'forge'))):
            for loader in loaders:
                with self.subTest(game=game, loader=loader):
                    code = self.adapted(game, loader)
                    for owner, entity in (('Fauna', 'LeafearEntity'), ('Species', 'Resident')):
                        self.assertIn('new TemptGoal(', code[entity])
                        self.assertEqual(code[owner].count('AnimalEntity.createAnimalAttributes()'), 1)
                    self.assertIn('MobEntity.createMobAttributes()', code['Species'])
                    self.assertIn('HostileEntity.createHostileAttributes()', code['Fauna'])


if __name__ == '__main__':
    unittest.main()
