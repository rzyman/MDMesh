import type { AppInfo } from '../api/deviceApps';
import type { AppUsageTotal } from '../api/deviceAppUsage';

/** A foreground time as whole hours and the minutes left over (rounded down: a minute shows once it has passed). */
export function hoursAndMinutes(seconds: number): { hours: number; minutes: number } {
  const totalMinutes = Math.floor(Math.max(0, seconds) / 60);
  return { hours: Math.floor(totalMinutes / 60), minutes: totalMinutes % 60 };
}

/** The apps' summed foreground time. */
export function totalSeconds(apps: readonly AppUsageTotal[]): number {
  return apps.reduce((sum, a) => sum + a.foregroundSeconds, 0);
}

/** An app's part of the total, 0-100; 0 when there is no time at all. */
export function sharePercent(seconds: number, total: number): number {
  return total > 0 ? (seconds / total) * 100 : 0;
}

/** The names the device's last app scan gave its packages. */
export function labelsByPackage(scanned: readonly AppInfo[] | undefined): ReadonlyMap<string, string> {
  return new Map((scanned ?? []).map((a) => [a.pkg, a.label]));
}
