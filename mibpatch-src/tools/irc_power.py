#!/usr/bin/env python3
"""Shows when the Columbus went to standby, switched off and booted.

Reads the "irc" folder of an export made with the GEM function
"Copy MMX/RCC CoF, ErL & ScS (only AU) to SD1":

    python3 tools/irc_power.py work/logs/<date>/<export>/RCC/<id>/irc [--all]

Without --all only the stops of dated boots and the statistics are printed;
with --all every power state change is listed as well.

The event numbers (EV_MMI_STATE_LEFT_..., EV_POWER_DELAY_NAV_...) are named in the text table of
/usr/sbin/ooc (mifs-stage1). File format, found by comparing the files with sloginfo:
  header    "IRC-File" 0 "V.x.y.z" 0 <NAME> 0
  ONOFFMMX  8 byte records: time u24, boot u16, class u8, id u8, value u8
  Timer     time u24, boot u16, year u16, month, day, hour, minute, second,
            then the software version ("1440") 0
Numbers are big-endian, times are in 10 ms since boot. NAME~1 holds the older
records and is read first.
"""
import argparse
import datetime
import os
import re
import sys
from collections import Counter, namedtuple

EVENT_STATE = 0x13
EVENT_NAVIGATION_DELAY = 0x96

STATE_STANDBY = 0x03
STATE_POWER_SAVE_1 = 0x0D
STATE_POWER_SAVE_2 = 0x0E
STATE_OFF = 0x10
STATE_NAMES = {
    0x01: "on",
    STATE_STANDBY: "standby",
    STATE_POWER_SAVE_1: "power save 1",
    STATE_POWER_SAVE_2: "power save 2",
    STATE_OFF: "off",
}
REST_STATES = (STATE_STANDBY, STATE_POWER_SAVE_1, STATE_POWER_SAVE_2, STATE_OFF)

Event = namedtuple("Event", "boot seconds id value")
Stop = namedtuple("Stop", "boot standby power_save off delay resumed")


def read_records(folder, name):
    """Returns the record bytes of NAME~1 and NAME without their headers."""
    parts = []
    for file_name in (name + "~1", name):
        path = os.path.join(folder, file_name)
        if not os.path.exists(path):
            continue
        with open(path, "rb") as file:
            data = file.read()
        header = re.match(rb"IRC-File\0[^\0]*\0[^\0]*\0", data)
        if not header:
            raise ValueError("%s: no IRC file header" % path)
        parts.append(data[header.end():])
    if not parts:
        raise FileNotFoundError("%s: no %s file" % (folder, name))
    return parts


def read_events(folder):
    events = []
    for data in read_records(folder, "ONOFFMMX"):
        for pos in range(0, len(data) - 7, 8):
            record = data[pos:pos + 8]
            events.append(Event(int.from_bytes(record[3:5], "big"),
                                int.from_bytes(record[0:3], "big") / 100,
                                record[6], record[7]))
    return events


def read_boot_times(folder):
    """Returns the start time of each boot for which the clock is known."""
    times = {}
    pattern = re.compile(rb"(.{3})(.{2})(.{2})(.)(.)(.)(.)(.)1440\0", re.DOTALL)
    for data in read_records(folder, "Timer"):
        for match in pattern.finditer(data):
            seconds = int.from_bytes(match[1], "big") / 100
            fields = [int.from_bytes(match[i], "big") for i in range(3, 9)]
            try:
                clock = datetime.datetime(*fields)
            except ValueError:
                continue
            if clock.year >= 2015:  # 1970 = clock not set yet
                times[int.from_bytes(match[2], "big")] = \
                    clock - datetime.timedelta(seconds=seconds)
    return times


def find_stops(events):
    """Collects each standby phase up to the off state or the return to on."""
    stops = []
    boot = standby = power_save = None
    delay = 0

    def finish(off=None, resumed=None):
        nonlocal standby, power_save
        if standby is not None:
            stops.append(Stop(boot, standby, power_save, off, delay, resumed))
        standby = power_save = None

    for event in events:
        if event.boot != boot:
            finish()
            boot, delay = event.boot, 0
        if event.id == EVENT_NAVIGATION_DELAY:
            delay = event.value
        elif event.id == EVENT_STATE:
            if event.value == STATE_STANDBY:
                if standby is None:
                    standby = event.seconds
            elif event.value == STATE_POWER_SAVE_1:
                if standby is not None and power_save is None:
                    power_save = event.seconds
            elif event.value == STATE_OFF:
                finish(off=event.seconds)
            elif event.value not in REST_STATES:
                finish(resumed=event.seconds)
    finish()
    return stops


def clock_text(times, boot, seconds):
    if boot in times:
        moment = times[boot] + datetime.timedelta(seconds=seconds)
        return moment.strftime("%Y-%m-%d %H:%M:%S")
    return "boot %d +%.0f s" % (boot, seconds)


def print_events(events, times):
    for event in events:
        if event.id == EVENT_STATE:
            text = STATE_NAMES.get(event.value, "state 0x%02x" % event.value)
        elif event.id == EVENT_NAVIGATION_DELAY:
            text = "navigation power delay %d" % event.value
        else:
            continue
        print("%5d  %-20s  %s" % (event.boot,
              clock_text(times, event.boot, event.seconds), text))
    print()


def print_stops(stops, times):
    print(" boot  standby at            delay  result")
    for stop in stops:
        if stop.boot not in times:
            continue
        if stop.off is not None:
            result = "off after %.0f s" % (stop.off - stop.standby)
        elif stop.resumed is not None:
            result = "resumed after %.0f s" % (stop.resumed - stop.standby)
        else:
            result = "log ends in %s" % ("power save" if stop.power_save else "standby")
        print("%5d  %-20s  %5d  %s" % (stop.boot,
              clock_text(times, stop.boot, stop.standby), stop.delay, result))
    print()


def print_statistics(events, stops, times):
    boots = {event.boot for event in events}
    print("Boots in the log: %d, with a known date: %d" % (len(boots), len(boots & set(times))))

    waits = Counter(round(s.power_save - s.standby) for s in stops if s.power_save)
    print("Standby to power save, seconds: count  %s" % dict(sorted(waits.items())))

    for delay in (0, 1):
        offs = Counter(round(s.off - s.power_save, -1) for s in stops
                       if s.off and s.power_save and bool(s.delay) == bool(delay))
        print("Power save to off with navigation delay %d, seconds: count  %s"
              % (delay, {int(k): v for k, v in sorted(offs.items())}))


def main():
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("folder", help='the "irc" folder of an export')
    parser.add_argument("--all", action="store_true", help="list every state change")
    options = parser.parse_args()
    try:
        events = read_events(options.folder)
        times = read_boot_times(options.folder)
    except (OSError, ValueError) as error:
        sys.exit("irc_power: %s" % error)
    stops = find_stops(events)
    if options.all:
        print_events(events, times)
    print_stops(stops, times)
    print_statistics(events, stops, times)


if __name__ == "__main__":
    main()
