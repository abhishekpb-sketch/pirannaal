"""
Generates the astronomy tables the app ships with, from NASA JPL's DE440s ephemeris (via Skyfield).

Outputs (big-endian binary, read by app/src/main/java/app/pirannaal/astro/EphemerisTables.kt):

  nakshatra.bin
      int32  magic 'NAK1'
      int32  count N
      int32  index (0..26) of the nakshatra that STARTS at the first transition
      int64  first transition, Unix epoch seconds (UTC)
      int32  N-1 deltas in seconds; transition k = transition k-1 + delta k
             (nakshatra index increases by 1 mod 27 at every transition)

  sankranti.bin
      int32  magic 'SAN1'
      int32  count M
      int32  sidereal sign index (0 = Mesha .. 11 = Meena) that the Sun ENTERS at the first entry
      int64  M absolute Unix epoch seconds (UTC); sign index increases by 1 mod 12 at every entry

Conventions (the ones Kerala panchangams and Drik Panchang use):
  * Geocentric apparent positions (light time + aberration), mean equinox of date
    (nutation cancels because the true Lahiri ayanamsa contains the same nutation).
  * Lahiri / Chitrapaksha ayanamsa: 23.245524743 deg at JD 2435553.5 (Swiss Ephemeris definition),
    carried with IAU 2006 general precession in longitude.

Usage: python generate_tables.py <ephemeris-dir> <output-dir> [start_year end_year]
"""
import math
import struct
import sys

import numpy as np
from skyfield.api import Loader
from skyfield.framelib import ecliptic_frame
from skyfield.nutationlib import iau2000a_radians

eph_dir, out_dir = sys.argv[1], sys.argv[2]
Y0 = int(sys.argv[3]) if len(sys.argv) > 3 else 1900
Y1 = int(sys.argv[4]) if len(sys.argv) > 4 else 2149

load = Loader(eph_dir)
eph = load('de440s.bsp')
ts = load.timescale()
earth, moon, sun = eph['earth'], eph['moon'], eph['sun']

NAK = 360.0 / 27.0


def ayanamsa_mean(tt):
    T = (tt - 2451545.0) / 36525.0
    T0 = (2435553.5 - 2451545.0) / 36525.0
    p = lambda T: 5028.796195 * T + 1.1054348 * T ** 2 + 0.00007964 * T ** 3 - 0.000023857 * T ** 4
    return 23.245524743 + (p(T) - p(T0)) / 3600.0


def sid_lon(body, tt):
    t = ts.tt_jd(tt)
    _, lon, _ = earth.at(t).observe(body).apparent().frame_latlon(ecliptic_frame)
    dpsi, _ = iau2000a_radians(t)
    return np.mod(lon.degrees - np.degrees(dpsi) - ayanamsa_mean(np.asarray(tt)), 360.0)


def crossings(body, tt_start, tt_end, step_days, width):
    """All instants where sidereal longitude crosses a multiple of `width` degrees, refined by Newton."""
    grid = np.arange(tt_start, tt_end + step_days, step_days)
    lon = sid_lon(body, grid)
    idx = np.floor(lon / width).astype(int)
    k = np.nonzero(idx[1:] != idx[:-1])[0]
    target = (idx[k + 1] % int(round(360 / width))) * width  # boundary entered
    # linear first guess
    l0, l1 = lon[k], lon[k + 1]
    span = np.mod(l1 - l0, 360.0)
    frac = np.mod(target - l0, 360.0) / span
    t = grid[k] + frac * step_days
    speed = span / step_days
    for _ in range(4):
        d = np.mod(sid_lon(body, t) - target + 180.0, 360.0) - 180.0
        t = t - d / speed
    resid = np.abs(np.mod(sid_lon(body, t) - target + 180.0, 360.0) - 180.0) / speed * 86400.0
    assert resid.max() < 0.05, resid.max()
    return t, idx[k + 1] % int(round(360 / width))


def tt_to_unix(tt):
    t = ts.tt_jd(tt)
    return np.round((t.ut1 - 2440587.5) * 86400.0).astype(np.int64)  # UT1 ~ UTC (|diff| < 0.9 s)


all_nt, all_ni, all_st, all_si = [], [], [], []
for y in range(Y0, Y1 + 1):
    a = ts.utc(y, 1, 1).tt
    b = ts.utc(y + 1, 1, 1).tt
    nt, ni = crossings(moon, a, b, 1.0 / 24.0, NAK)
    st, si = crossings(sun, a, b, 1.0, 30.0)
    all_nt.append(nt); all_ni.append(ni); all_st.append(st); all_si.append(si)
    if y % 25 == 0:
        print('year', y, len(nt), len(st), flush=True)

nt = np.concatenate(all_nt); ni = np.concatenate(all_ni)
st = np.concatenate(all_st); si = np.concatenate(all_si)
# de-duplicate crossings that fall exactly on a chunk edge
keep = np.concatenate([[True], np.diff(nt) > 0.1]); nt, ni = nt[keep], ni[keep]
keep = np.concatenate([[True], np.diff(st) > 1.0]); st, si = st[keep], si[keep]
assert np.all((ni[1:] - ni[:-1]) % 27 == 1), 'nakshatra sequence broken'
assert np.all((si[1:] - si[:-1]) % 12 == 1), 'sankranti sequence broken'

nu = tt_to_unix(nt)
su = tt_to_unix(st)
deltas = np.diff(nu)
assert deltas.min() > 60000 and deltas.max() < 100000, (deltas.min(), deltas.max())

with open(f'{out_dir}/nakshatra.bin', 'wb') as f:
    f.write(b'NAK1')
    f.write(struct.pack('>iiq', len(nu), int(ni[0]), int(nu[0])))
    f.write(deltas.astype('>i4').tobytes())
with open(f'{out_dir}/sankranti.bin', 'wb') as f:
    f.write(b'SAN1')
    f.write(struct.pack('>ii', len(su), int(si[0])))
    f.write(su.astype('>i8').tobytes())

print('nakshatra transitions', len(nu), 'min/max gap h', deltas.min() / 3600, deltas.max() / 3600)
print('sankrantis', len(su))
