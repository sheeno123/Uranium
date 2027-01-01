"""Looks for copied code between two projects, also when every name in it was changed.

    python compare.py OURS OTHER [--without BASE]... [--show 5]

OURS, OTHER and BASE are folders, or owner/repo@commit on GitHub. Those are only read as text, never saved or run.
--without leaves out what is already in BASE, for a fork: only what the fork added is then looked at.

How: comments, imports and package lines are dropped. Every name becomes the same word, numbers, texts and the
language's own words stay. Code counts as the same where 40 such words in a row are the same. Names don't matter,
so neither do scrambled ones. Small everyday pieces still match by chance, so compare with an unrelated mod, too.
Limit: it finds copied code, not a copied idea. Code that was rewritten from scratch isn't found.
"""
import argparse, concurrent.futures, json, os, re, sys, urllib.parse, urllib.request
from collections import defaultdict

RUN = 40        # words in a row
VARIED = 12     # different words among them, or tables and long lists match everything
KINDS = ('.java', '.glsl', '.vsh', '.fsh', '.gsh', '.csh', '.comp', '.vert', '.frag')
WORDS = set('''abstract assert boolean break byte case catch char class const continue default do double else enum extends final
finally float for if implements import instanceof int interface long native new package private protected public record return
short static super switch synchronized this throw throws transient try var void volatile while true false null yield sealed permits
vec2 vec3 vec4 ivec2 ivec3 ivec4 uvec2 uvec3 uvec4 mat2 mat3 mat4 uint bool in out inout uniform layout buffer shared sampler2D
texture texelFetch discard flat precision highp define ifdef ifndef endif elif version'''.split())
TOKEN = re.compile(r'''//[^\n]*|/\*.*?\*/|"""(?:\\.|[^\\])*?"""|"(?:\\.|[^"\\\n])*"|'(?:\\.|[^'\\\n])*'|'''
                   r'''0[xX][0-9a-fA-F_]+[lL]?|(?:\d[\d_]*\.?[\d_]*|\.\d+)(?:[eE][+-]?\d+)?[fFdDlLuU]?|[^\W\d][\w$]*|\n|\S''', re.S)


def get(url):
    with urllib.request.urlopen(urllib.request.Request(url, headers={'User-Agent': 'code-compare/1.0'}), timeout=60) as answer:
        return answer.read()


def files(place):
    """{path: text} of a folder or of owner/repo@commit."""
    if os.path.isdir(place):
        found = {}
        for folder, _, names in os.walk(place):
            for name in names:
                if name.endswith(KINDS):
                    path = os.path.join(folder, name)
                    with open(path, encoding='utf-8', errors='replace') as file:
                        found[os.path.relpath(path, place).replace('\\', '/')] = file.read()
        return found
    if not re.fullmatch(r'[\w.-]+/[\w.-]+@[\w.-]+', place):
        sys.exit(f'No such folder, and not owner/repo@commit: {place}')
    repo, commit = place.split('@')
    tree = json.loads(get(f'https://api.github.com/repos/{repo}/git/trees/{commit}?recursive=1'))
    if tree['truncated']:
        sys.exit(f'GitHub left files out of the list of {place}')
    paths = [e['path'] for e in tree['tree'] if e['type'] == 'blob' and e['path'].endswith(KINDS)]
    with concurrent.futures.ThreadPoolExecutor(12) as pool:
        texts = pool.map(lambda p: get(f'https://raw.githubusercontent.com/{repo}/{commit}/{urllib.parse.quote(p)}'), paths)
        return {path: text.decode('utf-8', 'replace') for path, text in zip(paths, texts)}


def words(text):
    """The words of a file without names, and the line of each."""
    text = re.sub(r'(?m)^[ \t]*(?:import|package)\b[^;\n]*;', '', text)
    out, lines, line = [], [], 1
    for token in TOKEN.findall(text):
        if token == '\n':
            line += 1
            continue
        if not token.startswith(('//', '/*')):
            name = token[0].isalpha() or token[0] in '_$'
            out.append('name' if name and token not in WORDS else token)
            lines.append(line)
        line += token.count('\n')
    return out, lines


def runs(tokens):
    """(place, key) of every run that is varied enough to say something."""
    for i in range(len(tokens) - RUN + 1):
        run = tokens[i:i + RUN]
        if len(set(run)) >= VARIED:
            yield i, hash(tuple(run))


def keys(project):
    return {key for text in project.values() for _, key in runs(words(text)[0])}


def compare(ours, other, bases=()):
    known = set().union(*(keys(base) for base in bases)) if bases else set()
    where = {}
    for path, text in other.items():
        tokens, lines = words(text)
        for i, key in runs(tokens):
            where.setdefault(key, (path, lines[i]))
    looked = same = 0
    pieces = []
    for path, text in ours.items():
        tokens, lines = words(text)
        new, hit = set(), {}
        for i, key in runs(tokens):
            if key not in known:
                new.update(range(i, i + RUN))
                if key in where:
                    hit[i] = where[key]
        covered = {n for i in hit for n in range(i, i + RUN)}
        looked += len(new)
        same += len(covered)
        start = None
        for n in sorted(covered) + [None]:
            if start is not None and n != last + 1:
                pieces.append((last - start + 1, path, lines[start], lines[last], *hit[start]))
                start = None
            if n is not None and start is None:
                start = n
            last = n
    return looked, same, sorted(pieces, reverse=True)


def check():
    """A copy with other names has to be found, other code must not be."""
    code = 'class A { int f(int a, int b) { for (int i = 0; i < a; i++) { if (b > 3 && i != 7) { b += a * 2 - i; } else { return "x".length() / b; } } return b ^ 5; } }'
    renamed = re.sub(r'\b(A|f|a|b|i|length)\b', lambda m: 'zz' + m[0] * 3, code).replace('{ ', '{ // hidden\n  ')
    different = 'class A { double g(double[] a) { double s = 0.5; while (s < a.length) { s = s * s + 1.25; do { s -= 9; } while (s > 100); } switch ((int) s) { case 1: break; default: s = -s; } return s; } }'
    looked, same, _ = compare({'a': code}, {'b': renamed})
    assert looked and looked == same, 'a renamed copy was missed'
    assert compare({'a': code}, {'b': different})[1] == 0, 'found a copy where there is none'
    assert compare({'a': code}, {'b': renamed}, [{'c': code}])[0] == 0, '--without does not leave out'


if __name__ == '__main__':
    check()
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('ours')
    parser.add_argument('other')
    parser.add_argument('--without', action='append', default=[])
    parser.add_argument('--show', type=int, default=5)
    args = parser.parse_args()
    ours, other = files(args.ours), files(args.other)
    if not ours or not other:
        sys.exit('No code found in one of the two')
    looked, same, pieces = compare(ours, other, [files(base) for base in args.without])
    print(f'{args.ours} ({len(ours)} files) against {args.other} ({len(other)} files)')
    print(f'looked at {looked} words, the same: {same} = {100 * same / max(1, looked):.2f} %, longest piece {pieces[0][0] if pieces else 0} words')
    for length, path, first, last, there, line in pieces[:args.show]:
        print(f'   {length} words: {path}:{first}-{last}  <->  {there}:{line}')
