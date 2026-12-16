import { describe, expect, it } from 'vitest';
import { hoursAndMinutes, labelsByPackage, sharePercent, totalSeconds } from './appUsage';

describe('app usage', () => {
  it('shows a minute once it has passed', () => {
    expect(hoursAndMinutes(59)).toEqual({ hours: 0, minutes: 0 });
    expect(hoursAndMinutes(3 * 3600 + 15 * 60 + 59)).toEqual({ hours: 3, minutes: 15 });
    expect(hoursAndMinutes(-5)).toEqual({ hours: 0, minutes: 0 });
  });

  it('gives each app its part of the total, none when nothing was used', () => {
    expect(totalSeconds([{ packageName: 'a.b', foregroundSeconds: 30 }, { packageName: 'c.d', foregroundSeconds: 90 }])).toBe(120);
    expect(sharePercent(30, 120)).toBe(25);
    expect(sharePercent(0, 0)).toBe(0);
  });

  it('names a package by the last scan, when it listed it', () => {
    const labels = labelsByPackage([{ pkg: 'com.whatsapp', label: 'WhatsApp' }]);
    expect(labels.get('com.whatsapp')).toBe('WhatsApp');
    expect(labels.get('org.mozilla.firefox')).toBeUndefined();
    expect(labelsByPackage(undefined).size).toBe(0);
  });
});
