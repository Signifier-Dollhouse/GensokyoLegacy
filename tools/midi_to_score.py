#!/usr/bin/env python3
"""Convert the first N seconds of a MIDI file's lead channels into a doll trumpet score.

The score is a JSON resource the doll reads when it performs (doc/design/doll/control.md §5.7).
Seconds are quantized to game ticks at 20 TPS, and every tick keeps only the highest note among the
chosen channels, so an octave-doubled lead collapses to its top line. The pitch base is the median of
that line, which centres it in the 0.5..2.0 playback window the trumpet supports.

usage: midi_to_score.py <file.mid> [--seconds 60] [--channels 5,14] [--base auto]
                        [--name th07_07] [-o out.json]
"""

import argparse
import json
import struct
import sys
from collections import defaultdict


def vlq(data, i):
    n = 0
    while True:
        b = data[i]
        i += 1
        n = (n << 7) | (b & 0x7F)
        if not (b & 0x80):
            return n, i


def parse(path):
    """Return (division, tempo_map, events) where events are (abs_tick, channel, pitch, program)."""
    data = open(path, 'rb').read()
    if data[:4] != b'MThd':
        raise SystemExit(f'{path}: not a Standard MIDI File')
    hlen = struct.unpack('>I', data[4:8])[0]
    fmt, ntrks, division = struct.unpack('>HHH', data[8:14])
    if division & 0x8000:
        raise SystemExit(f'{path}: SMPTE time division is not supported')

    events = []
    tempo_map = []
    i = 8 + hlen
    for _ in range(ntrks):
        if data[i:i + 4] != b'MTrk':
            raise SystemExit(f'{path}: corrupt track chunk at {i}')
        tlen = struct.unpack('>I', data[i + 4:i + 8])[0]
        i += 8
        end = i + tlen
        abs_tick = 0
        running = None
        while i < end:
            delta, i = vlq(data, i)
            abs_tick += delta
            b = data[i]
            if b == 0xFF:
                i += 1
                meta = data[i]
                i += 1
                mlen, i = vlq(data, i)
                if meta == 0x51 and mlen == 3:
                    tempo_map.append((abs_tick, int.from_bytes(data[i:i + 3], 'big')))
                i += mlen
                continue
            if b in (0xF0, 0xF7):
                i += 1
                mlen, i = vlq(data, i)
                i += mlen
                continue
            if b & 0x80:
                status = b
                i += 1
                running = status
            else:
                status = running
            hi = status & 0xF0
            ch = status & 0x0F
            if hi == 0xC0:
                events.append((abs_tick, ch, None, data[i]))
                i += 1
            elif hi in (0x80, 0x90):
                pitch = data[i]
                vel = data[i + 1]
                i += 2
                if hi == 0x90 and vel > 0:
                    events.append((abs_tick, ch, pitch, None))
            elif hi in (0xA0, 0xB0, 0xE0):
                i += 2
            elif hi == 0xD0:
                i += 1
        i = end
    return division, tempo_map, events


def seconds_of(division, tempo_map, tick):
    """Absolute MIDI tick -> seconds, following the tempo map."""
    if not tempo_map:
        tempo_map = [(0, 500000)]
    tempo_map = sorted(tempo_map)
    sec = 0.0
    last_tick = 0
    us = tempo_map[0][1]
    for t, tempo in tempo_map:
        if t >= tick:
            break
        sec += (t - last_tick) * us / 1e6 / division
        last_tick = t
        us = tempo
    return sec + (tick - last_tick) * us / 1e6 / division


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('midi')
    ap.add_argument('--seconds', type=float, default=60.0, help='how much of the piece to take')
    ap.add_argument('--ticks-per-second', type=int, default=20, help='game ticks per second')
    ap.add_argument('--channels', default='', help='comma-separated MIDI channels; default picks the lead')
    ap.add_argument('--base', default='auto', help='"auto" (median of the melody) or a MIDI note')
    ap.add_argument('--name', default=None)
    ap.add_argument('-o', '--out', default=None)
    args = ap.parse_args()

    division, tempo_map, events = parse(args.midi)
    if not tempo_map:
        tempo_map = [(0, 500000)]

    channels = {int(c) for c in args.channels.split(',') if c.strip()} if args.channels else None
    best = {}
    if channels is None:
        # the lead is the busiest non-drum channel whose notes sit above its channel median
        stats = defaultdict(list)
        for tick, ch, pitch, _ in events:
            if ch != 9 and pitch is not None and seconds_of(division, tempo_map, tick) < args.seconds:
                stats[ch].append(pitch)
        if not stats:
            raise SystemExit('no melodic notes found')
        channels = {max(stats, key=lambda c: (len(stats[c]), sum(stats[c]) / len(stats[c])))}
        print(f'auto-selected channel(s): {sorted(channels)}', file=sys.stderr)

    for tick, ch, pitch, _ in events:
        if pitch is None or ch not in channels:
            continue
        sec = seconds_of(division, tempo_map, tick)
        if sec >= args.seconds:
            continue
        slot = int(round(sec * args.ticks_per_second))
        if slot not in best or pitch > best[slot]:
            best[slot] = pitch

    if not best:
        raise SystemExit('no notes in the chosen window')

    pitches = sorted(best.values())
    span = pitches[-1] - pitches[0]
    base = int(round((pitches[0] + pitches[-1]) / 2)) if args.base == 'auto' else int(args.base)
    if span > 24:
        print(f'warning: melody spans {span} semitones; clamping to the 0.5..2.0 pitch window',
              file=sys.stderr)
        low, high = base - 12, base + 12
        best = {t: min(max(p, low), high) for t, p in best.items()}

    notes = [[tick, pitch] for tick, pitch in sorted(best.items())]
    last = notes[-1][0]
    name = args.name or args.midi.split('/')[-1].split('\\')[-1].rsplit('.', 1)[0]
    source = args.midi.split('/')[-1].split('\\')[-1]
    rows = []
    for i in range(0, len(notes), 8):
        rows.append('\t\t' + ', '.join(f'[{t}, {p}]' for t, p in notes[i:i + 8]))
    text = ('{\n'
            f'\t"name": {json.dumps(name)},\n'
            f'\t"source": {json.dumps(source)},\n'
            f'\t"base": {base},\n'
            f'\t"length": {last + args.ticks_per_second},\n'
            f'\t"notes": [\n' + ',\n'.join(rows) + '\n\t]\n'
            '}\n')
    if args.out:
        open(args.out, 'w', encoding='utf-8').write(text)
        print(f'{len(notes)} notes, {last / args.ticks_per_second:.1f}s, base {base} -> {args.out}',
              file=sys.stderr)
    else:
        print(text)


if __name__ == '__main__':
    main()
