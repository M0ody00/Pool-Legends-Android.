"""Synthesize the offline lounge loop with only the Python standard library."""
import array
import math
import sys
import wave
from pathlib import Path

rate = 16000
beat = 0.40
chords = [(50, 53, 57, 60), (46, 50, 53, 57), (48, 52, 55, 58), (45, 49, 52, 55)]
samples = array.array('h', [0]) * round(rate * beat * 32)

def pluck(midi, onset, length, gain):
    frequency = 440 * 2 ** ((midi - 69) / 12)
    for i in range(round(length * rate)):
        t = i / rate
        phase = math.tau * frequency * t
        env = min(1, t / .012) * math.exp(-4*t/length) * min(1,(length-t)/.025)
        value = math.sin(phase) + .22 * math.sin(2*phase) + .08 * math.sin(3*phase)
        at = (round(onset*rate) + i) % len(samples)
        samples[at] += round(12500 * gain * value * env)

for bar, chord in enumerate(chords * 2):
    onset = bar * 4 * beat
    for step, note in [(0,chord[0]-12),(2,chord[2]-12)]:
        pluck(note, onset+step*beat, .56, .40)
    for j, note in enumerate(chord):
        pluck(note+12, onset+(.65+j*.075)*beat, .85, .13)
    pluck(chord[(bar+2)%4]+24, onset+2.65*beat, .66, .16)
    pluck(chord[(bar+1)%4]+24, onset+3.55*beat, .35, .14)
if sys.byteorder != 'little':
    samples.byteswap()
target = Path('app/src/main/res/raw/lounge.wav')
target.parent.mkdir(parents=True, exist_ok=True)
with wave.open(str(target), 'wb') as audio:
    audio.setparams((1, 2, rate, 0, 'NONE', ''))
    audio.writeframes(samples.tobytes())
