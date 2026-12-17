import { apiClient } from './client';

// Each app's foreground time on the device: GET /private/agent/v1/devices/{n}/appUsage?days=
// The agent reports a day per app on every check-in; the server keeps 90 days (device_app_usage).

export interface AppUsageTotal {
  packageName: string;
  foregroundSeconds: number;
}

export interface AppUsage {
  /** The agent can read the phone's usage data (it advertises device.appUsage). */
  reported: boolean;
  /** The last day the device reported (YYYY-MM-DD, its own calendar), where the range ends; absent if none. */
  lastDay?: string | null;
  /** How many days, ending with lastDay, the totals cover. */
  days: number;
  /** Most used first. */
  apps: AppUsageTotal[];
}

export function getAppUsage(deviceId: string, days: number, signal?: AbortSignal): Promise<AppUsage> {
  return apiClient.get<AppUsage>(
    `/private/agent/v1/devices/${encodeURIComponent(deviceId)}/appUsage?days=${days}`,
    signal,
  );
}
