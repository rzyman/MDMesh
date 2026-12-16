// The device page's App usage tab: each app's time over the chosen range, named from the latest app scan, and its
// states for a phone that doesn't share its usage. Rendered through the real routes, against a stubbed API.
import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import { beforeAll, describe, expect, it } from 'vitest';
import type { CommandHistoryItem } from '../api/commands';
import type { AppUsage } from '../api/deviceAppUsage';
import { AppRoutes } from '../App';
import { renderInConsole, stubApi } from '../test/console';

const DEVICE = { id: 7, number: 'WH-1', description: 'Front desk', configurationId: 3, lastUpdate: Date.now() };

const scanNamingWhatsApp: CommandHistoryItem = {
  id: 9,
  type: 'apps.scan',
  status: 'done',
  detail: JSON.stringify({ apps: [{ pkg: 'com.whatsapp', label: 'WhatsApp' }] }),
  createdAt: Date.now() - 60_000,
  completedAt: Date.now() - 60_000,
};

const weekOfTwoApps: AppUsage = {
  reported: true,
  lastDay: '2026-12-16',
  days: 7,
  apps: [
    { packageName: 'com.whatsapp', foregroundSeconds: 3 * 3600 + 15 * 60 },
    { packageName: 'org.mozilla.firefox', foregroundSeconds: 45 * 60 + 59 },
  ],
};

/** DEVICE's API answering the app usage of each range with `usageFor(days)`; returns the ranges asked for. */
function openUsage(usageFor: (days: number) => AppUsage) {
  const asked: number[] = [];
  stubApi((path) => {
    const url = new URL(path, 'http://console');
    const p = url.pathname.replace('/rest/private', '');
    if (p === '/devices/search') return { devices: { items: [DEVICE], totalItemsCount: 1 }, configurations: {} };
    if (p === `/devices/number/${DEVICE.number}`) return DEVICE;
    if (p === `/agent/v1/devices/${DEVICE.number}/commands`) return [scanNamingWhatsApp];
    if (p === `/agent/v1/devices/${DEVICE.number}/appUsage`) {
      const days = Number(url.searchParams.get('days'));
      asked.push(days);
      return usageFor(days);
    }
    return null;
  });
  renderInConsole(<AppRoutes />, { path: `/devices/${DEVICE.number}?tab=usage` });
  return asked;
}

const panel = () => screen.getByRole('tabpanel');
const rows = () =>
  within(panel())
    .getAllByRole('row')
    .slice(1)
    .map((r) => [...r.querySelectorAll('td')].slice(0, 3).map((td) => td.textContent));

describe('the App usage tab', () => {
  beforeAll(() => import('./DeviceDetailPage'), 30_000);

  it('lists the last week most used first, by the scan’s names, with the total', async () => {
    const asked = openUsage(() => weekOfTwoApps);
    await within(await screen.findByRole('tabpanel')).findByRole('table');
    expect(rows()).toEqual([
      ['WhatsApp', 'com.whatsapp', '3 h 15 min'],
      ['org.mozilla.firefox', 'org.mozilla.firefox', '45 min'],
    ]);
    expect(within(panel()).getByText('4 h 0 min in total', { exact: false })).toBeTruthy();
    expect(within(panel()).getByRole('progressbar', { name: '81% of the time' })).toBeTruthy();
    expect(asked).toEqual([7]);
  });

  it('asks again for the range picked', async () => {
    const asked = openUsage((days) => ({ ...weekOfTwoApps, days, apps: days === 1 ? [] : weekOfTwoApps.apps }));
    await within(await screen.findByRole('tabpanel')).findByRole('table');
    fireEvent.click(within(panel()).getByRole('radio', { name: 'Today' }));
    expect(await within(panel()).findByText('No app on screen in this range')).toBeTruthy();
    expect(asked).toEqual([7, 1]);
  });

  it('says how to grant access when the phone never shared its usage', async () => {
    openUsage(() => ({ reported: false, lastDay: null, days: 7, apps: [] }));
    expect(await within(await screen.findByRole('tabpanel')).findByText('The phone doesn’t share its app usage')).toBeTruthy();
    expect(within(panel()).getByText('adb shell appops set com.mdmesh.agent GET_USAGE_STATS allow')).toBeTruthy();
  });

  it('keeps showing what a phone reported before it stopped sharing', async () => {
    openUsage(() => ({ ...weekOfTwoApps, reported: false }));
    await within(await screen.findByRole('tabpanel')).findByRole('table');
    expect(within(panel()).getByText('The phone no longer shares its app usage', { exact: false })).toBeTruthy();
  });

  it('waits for the first report from a phone that shares its usage', async () => {
    openUsage(() => ({ reported: true, lastDay: null, days: 7, apps: [] }));
    await waitFor(() => expect(within(panel()).getByText('No app usage reported yet')).toBeTruthy());
  });
});
