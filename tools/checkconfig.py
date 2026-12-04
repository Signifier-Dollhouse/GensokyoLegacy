#!/usr/bin/env python3
"""Cross-check a generated structure_config.json against the shipped template.

Reads the boxes straight out of the datamap so the checked values can never
drift from what actually ships. A structure now stores one box set per jigsaw
piece, so each piece is checked against its own template: "root" is the file
given on the command line, every other part is <part>.nbt beside it.
"""
import json
import os
import sys
from collections import defaultdict, deque

sys.path.insert(0, 'tools')
from structview import load_blocks
from indoor import state_of

CONFIG = 'src/generated/resources/data/gensokyolegacy/gensokyolegacy_config/structure_config/main.json'
BED_DATA = 'src/generated/resources/data/gensokyolegacy/gensokyolegacy_config/bed_data/main.json'

# rooms that must stay reachable from the house, so a structure that is not
# wired at all (or has no interior) is not held to the graph checks
SKIP_GRAPH = {'hakurei_shrine', 'morichika_shop'}

# room-name pairs that touch but must never be joined by a node
FORBIDDEN_EDGES = [
    ('tower_hall', 'corridor_up'),
    ('corridor_gnd', 'corridor_up'),
]


def outdoor_set(size, st):
    sx, sy, sz = size
    seen = set()
    q = deque()

    def seed(pts):
        for p in pts:
            if st.get(p, '.') != '.' and p not in seen:
                seen.add(p); q.append(p)

    seed((x, y, z) for x in range(sx) for y in range(sy) for z in (0, sz - 1))
    seed((x, y, z) for x in range(sx) for z in range(sz) for y in (0, sy - 1))
    seed((x, y, z) for y in range(sy) for z in range(sz) for x in (0, sx - 1))
    while q:
        x, y, z = q.popleft()
        for d in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
            n = (x + d[0], y + d[1], z + d[2])
            if 0 <= n[0] < sx and 0 <= n[1] < sy and 0 <= n[2] < sz \
               and st.get(n, '.') != '.' and n not in seen:
                seen.add(n); q.append(n)
    return seen


def cells(box):
    x0, y0, z0, x1, y1, z1 = box
    return {(x, y, z) for x in range(x0, x1 + 1) for y in range(y0, y1 + 1) for z in range(z0, z1 + 1)}


def piece_path(part, template):
    if part == 'root':
        return template
    return os.path.join(os.path.dirname(template), part + '.nbt')


def piece_rooms(pc):
    interior = pc.get('interior') or {}
    if interior.get('rooms'):
        rooms = [(r['name'], r['bound'], r.get('owner')) for r in interior['rooms']]
        return rooms, interior.get('nodes', []), True
    rooms = [('room_%d' % i, b, None) for i, b in enumerate(pc.get('rooms', []))]
    return rooms, [], False


def room_graph(structure_id, rooms, nodes, sets, grid, entities):
    """Validate a piece's own graph; node indices are piece-local in the JSON."""
    ok = True
    print('    room graph:')
    if structure_id in SKIP_GRAPH or not rooms:
        print('      skipped (legacy room boxes, no interior graph)')
        return ok
    adj = defaultdict(set)
    for n in nodes:
        ra, rb = n['roomA'], n['roomB']
        if rb < 0:
            continue
        if not (0 <= ra < len(rooms)) or not (0 <= rb < len(rooms)):
            ok = False
            print('      BAD node references a room index out of range: %d/%d' % (ra, rb))
            continue
        adj[ra].add(rb)
        adj[rb].add(ra)
    incident = set(adj)
    entry_rooms = set()
    for n in nodes:
        if n['roomB'] < 0:
            incident.add(n['roomA'])
            entry_rooms.add(n['roomA'])
    for i, (name, _, _) in enumerate(rooms):
        if i not in incident:
            ok = False
            print('      BAD %s carries no node at all' % name)
    # outdoor transfers join components, so each component only needs one entry;
    # a component with none can never be entered or left
    seen = set()
    comps = []
    for i in range(len(rooms)):
        if i in seen:
            continue
        comp = set()
        stack = [i]
        while stack:
            cur = stack.pop()
            if cur in seen:
                continue
            seen.add(cur)
            comp.add(cur)
            stack.extend(adj[cur] - seen)
        comps.append(comp)
    for comp in comps:
        if not (comp & entry_rooms):
            ok = False
            print('      BAD component %s has no entry node'
                  % ', '.join(sorted(rooms[i][0] for i in comp)))
    if ok:
        print('      all %d rooms wired, each component has an entry' % len(rooms))
    for n in nodes:
        a, b = n['roomA'], n['roomB']
        if b < 0:
            continue
        touch = any(
            (c[0] + d[0], c[1] + d[1], c[2] + d[2]) in sets[b]
            for c in sets[a]
            for d in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1))
        )
        if not touch:
            print('      note: %s <-> %s declared but the boxes share no face'
                  % (rooms[a][0], rooms[b][0]))

    byname = {name: i for i, (name, _, _) in enumerate(rooms)}
    print('    forbidden edges (touching but must stay unwired):')
    for x, y in FORBIDDEN_EDGES:
        if x not in byname or y not in byname:
            continue
        wired = [n for n in nodes
                 if {n['roomA'], n['roomB']} == {byname[x], byname[y]}]
        if wired:
            ok = False
            print('      BAD %s <-> %s is wired' % (x, y))
        else:
            print('      OK  %s <-> %s unwired' % (x, y))

    print('    private rooms:')
    try:
        beds = json.load(open(BED_DATA))['values']
    except OSError:
        beds = {}
    bed_cells = defaultdict(list)
    for pos, state in grid.items():
        block = state.split('[')[0]
        if block in beds:
            bed_cells[beds[block]['type']].append(pos)
    for i, (name, _, owner) in enumerate(rooms):
        if not owner:
            continue
        if owner not in entities:
            ok = False
            print('      BAD %s is private to %s, which is not a resident' % (name, owner))
            continue
        # a bed is occupied from the cell above the bed block
        wrong = [p for p in bed_cells.get(owner, [])
                 if (p[0], p[1] + 1, p[2]) not in sets[i]]
        if wrong:
            ok = False
            print('      BAD %s is private to %s but her bed at %s is outside it'
                  % (name, owner, ', '.join(str(p) for p in wrong)))
        else:
            print('      OK  %s private to %s' % (name, owner))
    return ok


def main(structure_id, template):
    cfg = json.load(open(CONFIG))['values']['gensokyolegacy:' + structure_id]
    pieces = cfg.get('pieces')
    if not pieces:
        # old flat layout: treat the whole config as one root piece
        pieces = [{
            'part': 'root', 'rooms': cfg.get('rooms', []),
            'interior': cfg.get('interior') or {}, 'house': cfg.get('house', []),
        }]
    ok = True

    print('%s  %d piece(s)' % (structure_id, len(pieces)))

    root = {}
    for pc in pieces:
        part = pc.get('part', 'root')
        path = piece_path(part, template)
        if not os.path.exists(path):
            ok = False
            print('  [%s] BAD template %s does not exist' % (part, path))
            continue
        size, palette, grid, ents = load_blocks(path)
        sx, sy, sz = size
        st = {p: state_of(v) for p, v in grid.items()}
        out = outdoor_set(size, st)

        print('  [%s] template %s  %dx%dx%d' % (part, os.path.basename(path), sx, sy, sz))

        house = pc.get('house', [])
        print('    house boxes: %s' % house)
        hcells = set()
        for b in house:
            hcells |= cells(b)
        print('      raster cells: %d' % len(hcells))

        rooms, nodes, has_interior = piece_rooms(pc)
        print('    rooms: %d%s' % (len(rooms), '' if has_interior else ' (legacy boxes)'))
        sets = []
        for name, b, owner in rooms:
            c = cells(b)
            sets.append(c)
            leaked = [p for p in c if st.get(p, '.') == '-' and p in out]
            outside = [p for p in c if p not in hcells]
            # an extra piece is an outbuilding or stall, often open to the sky; only the
            # root building's rooms are required to be free of outdoor air
            bad = outside or (leaked and part == 'root')
            if bad:
                ok = False
            tag = '' if not owner else '  private to %s' % owner
            leak_msg = 'leaked=%d' % len(leaked)
            if leaked and part != 'root':
                leak_msg += ' (open piece)'
            print('      %-12s %-26s %5d cells  air %5d  %s%s'
                  % (name, str(b), len(c), sum(1 for p in c if st.get(p, '.') == '-'),
                     'OK' if not bad else 'BAD %s outside-house=%d' % (leak_msg, len(outside)),
                     tag))

        print('    disjointness:')
        disjoint = True
        for i in range(len(sets)):
            for j in range(i + 1, len(sets)):
                if sets[i] & sets[j]:
                    ok = disjoint = False
                    print('      OVERLAP %s / %s' % (rooms[i][0], rooms[j][0]))
        print('      %s' % ('all disjoint' if disjoint else 'see above'))

        entities = set(cfg.get('entities', []))
        piece_ok = room_graph(structure_id, rooms, nodes, sets, grid, entities) if has_interior else True
        ok = ok and piece_ok

        print('    nodes:')
        for n in nodes:
            pa = tuple(n['posA']); pb = tuple(n['posB']); ra = n['roomA']; rb = n['roomB']
            shared = pa == pb
            checks = [(pa, 'posA', ra)] + ([] if shared else [(pb, 'posB', rb)])
            line = []
            for pos, which, ri in checks:
                inside = pos in sets[ri]
                air = st.get(pos, '#') == '-'
                below = st.get((pos[0], pos[1] - 1, pos[2]), '#') == '.'
                good = inside and air and below
                if not good:
                    ok = False
                line.append('%s%s:%s/air=%s/sup=%s' % (which, pos, rooms[ri][0], air, below))
            kind = 'entry' if rb < 0 else ('shared' if shared else 'dual/stair')
            print('      %-11s %-2d->%-2d  %s' % (kind, ra, rb, '  '.join(line)))

        if part == 'root':
            root = dict(size=size, grid=grid, st=st, rooms=rooms, nodes=nodes, sets=sets)

    # stairs are a root-template feature (the tower run); extra pieces have none
    print('  stairs:')
    grid = root.get('grid', {})
    st = root.get('st', {})
    rooms = root.get('rooms', [])
    sets = root.get('sets', [])
    nodes = root.get('nodes', [])
    # the run is the bottom-half spruce stair chain inside the stair shaft:
    # each step one along x and one up in y. Decorative spruce stairs on the
    # tower shelves are top-half and sit outside z15-16, so they drop out.
    cand = sorted(p for p, v in grid.items()
                  if 'spruce_stairs' in v and 'half=bottom' in v
                  and 15 <= p[2] <= 16 and p[1] <= 6)
    chain = set()
    for start in cand:
        if any(abs(c[0] - start[0]) <= 1 and abs(c[1] - start[1]) <= 1 for c in chain):
            continue
        group = {start}
        changed = True
        while changed:
            changed = False
            for c in cand:
                if c in group:
                    continue
                if any(abs(c[0] - g[0]) == 1 and abs(c[1] - g[1]) == 1 for g in group):
                    group.add(c); changed = True
        if len(group) > len(chain):
            chain = group
    run = sorted(chain, key=lambda p: p[1])
    if len(run) < 3:
        print('    no unambiguous stair run found for this structure, skipping')
        print()
        print('RESULT:', 'PASS' if ok else 'FAIL')
        return 0 if ok else 1
    lo, hi = run[0], run[-1]
    print('    run: %s' % ', '.join(str(c) for c in run))
    print('    lowest stair %s   highest stair %s' % (str(lo), str(hi)))
    dual = [n for n in nodes
            if tuple(n['posA']) != tuple(n['posB']) and n['roomB'] >= 0]
    for n in dual:
        pa = tuple(n['posA']); pb = tuple(n['posB'])
        da = max(abs(pa[0] - lo[0]), abs(pa[1] - lo[1]), abs(pa[2] - lo[2]))
        db = max(abs(pb[0] - hi[0]), abs(pb[1] - hi[1]), abs(pb[2] - hi[2]))
        # boxes must stay disjoint, so "touching" means sharing a face, not
        # overlapping: some cell of one is orthogonally adjacent to the other
        touching = any(
            (c[0] + d[0], c[1] + d[1], c[2] + d[2]) in sets[n['roomB']]
            for c in sets[n['roomA']]
            for d in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1))
        )
        print('    node %s -> %s : %d block(s) from lowest, %d from highest, rooms touch=%s'
              % (str(pa), str(pb), da, db, touching))
        if da != 1 or db != 1 or not touching:
            ok = False
        if pa not in run and pb not in run:
            print('      (staging cells sit clear of the run itself)')

    print()
    print('RESULT:', 'PASS' if ok else 'FAIL')
    return 0 if ok else 1


if __name__ == '__main__':
    sys.exit(main(sys.argv[1], sys.argv[2]))
