"""Exercise the closed-world journal check without launching a game."""
from copy import deepcopy
import unittest
from save_check import settlement_studies


class MarketTests(unittest.TestCase):
    def setUp(self):
        # Signed ints from the NBT UUIDs of the two synthetic market visitors.
        self.records=[]
        for number,mask in [(1,128),(2,2147500096)]:
            self.records.append(dict(Explorer=[1682273877,-1628091344,-1210615921,144965632+number],
                                     Studies=[0,mask],Sightings=[0,mask],Visited=0))

    def test_nbt_list_order_is_irrelevant(self):
        self.assertEqual(settlement_studies(self.records[::-1]),
                         {'cook_customer':[71],'weaver_customer':[70,78,95]})

    def test_another_customer_cannot_own_the_record(self):
        one,two=self.records
        one['Explorer'],two['Explorer']=two['Explorer'],one['Explorer']
        with self.assertRaises(AssertionError):
            settlement_studies(self.records)

    def test_added_or_missing_journal_slots(self):
        for i in (0,1):
            for slot in (70,71,78,95):
                for fields in (('Studies',),('Sightings',),('Studies','Sightings')):
                    with self.subTest(visitor=i+1,slot=slot,fields=fields):
                        records=deepcopy(self.records)
                        for field in fields:
                            records[i][field][1]^=1<<(slot-64)
                        with self.assertRaises(AssertionError):
                            settlement_studies(records)


if __name__=='__main__':
    unittest.main()
