"""Run with python -m unittest tools.guide.test_changes from the project root."""
import unittest
from unittest.mock import patch

from . import changes
from .check import check_history


class ReleaseNotesTests(unittest.TestCase):
    def test_first_seven_still_available(self):
        records = changes.history_for(changes.HISTORY[0].version)
        versions = {record.version for record in records}
        for number in range(1, 8):
            self.assertIn(f'2.2.0-beta.{number}', versions)

    def test_missing_or_invalid_notes_block_export(self):
        rows = tuple(changes.HISTORY[0]._replace(version=f'3.0.0-beta.{n}', day='2026-12-30')
                     for n in (3, 2, 1))
        a, b, c = rows
        for sample in (
            rows[1:], rows[:-1], (a,) + rows[2:], rows + (rows[-1],),
            (a, c, b),
            (a._replace(day='2000-01-01'),) + rows[1:],
            (a._replace(details=()),) + rows[1:],
            (a._replace(details=(changes.Section('更改', ()),)),) + rows[1:],
            (a._replace(details=(changes.Section(' ', ('内容',)),)),) + rows[1:],
            (a._replace(upgrade='  '),) + rows[1:],
        ):
            with self.subTest(first=sample[0].version), patch.object(changes, 'HISTORY', sample):
                with self.assertRaises(ValueError):
                    changes.history_for(a.version)

    def test_primer_links_and_body(self):
        row = changes.Change('3.0.0-beta.1', '2026-12-30', '绳井', '三层',
                             '从这里走。', (changes.Section('新增', ('沿[[fault/roots|旧路]]下井。',)),), '先备份。')
        markup = """<article data-page="changelog">
<h3 data-release="3.0.0-beta.1">绳井<time datetime="2026-12-30"></time></h3>
<div class="changes">从这里走。<h4>新增</h4>沿<a href="index.html#fault/roots">旧路</a>下井。先备份。</div>
</article>"""
        with patch.object(changes, 'HISTORY', (row,)):
            check_history(markup, row.version, 'index.html', {'fault/roots'})
            for broken in (markup.replace('index.html#', '#'), markup.replace('先备份。', '')):
                with self.assertRaises(AssertionError):
                    check_history(broken, row.version, 'index.html', {'fault/roots'})
            with self.assertRaises(AssertionError):
                check_history(markup, row.version, 'index.html', set())
