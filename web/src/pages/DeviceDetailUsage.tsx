import { useEffect, useId, useMemo, useState, type ReactNode } from 'react';
import { defineMessage, defineMessages, FormattedMessage, useIntl, type MessageTag } from 'react-intl';
import type { CommandHistoryItem } from '../api/commands';
import { getAppUsage, type AppUsage, type AppUsageTotal } from '../api/deviceAppUsage';
import { hoursAndMinutes, labelsByPackage, sharePercent, totalSeconds } from '../data/appUsage';
import { latestScan } from '../data/deviceApps';
import {
  Button,
  Callout,
  Card,
  CardHeader,
  EmptyState,
  ErrorState,
  IconClock,
  IconInfo,
  IconSync,
  ProgressBar,
  Segmented,
  SkeletonRows,
  Table,
  type Column,
} from '../ui';

const appUsageMessages = defineMessages({
  title: { id: 'device.appUsage.title', defaultMessage: 'App usage' },
  subtitle: {
    id: 'device.appUsage.subtitle',
    defaultMessage: 'Time each app was on screen while the screen was on and unlocked, by the phone’s own calendar.',
  },
  range: { id: 'device.appUsage.range', defaultMessage: 'Time range' },
  today: { id: 'device.appUsage.range.today', defaultMessage: 'Today' },
  refresh: { id: 'device.appUsage.refresh', defaultMessage: 'Refresh' },
  thing: { id: 'device.appUsage.loadFailed', defaultMessage: 'the app usage' },
  loading: { id: 'device.appUsage.loading', defaultMessage: 'Loading the app usage' },
  noAccessTitle: { id: 'device.appUsage.noAccess.title', defaultMessage: 'The phone doesn’t share its app usage' },
  stopped: {
    id: 'device.appUsage.stopped',
    defaultMessage: 'The phone no longer shares its app usage. Below is what it reported before.',
  },
  waitingTitle: { id: 'device.appUsage.waiting.title', defaultMessage: 'No app usage reported yet' },
  waitingBody: { id: 'device.appUsage.waiting.body', defaultMessage: 'It arrives with the phone’s next check-in.' },
  emptyTitle: { id: 'device.appUsage.empty.title', defaultMessage: 'No app on screen in this range' },
  emptyBody: { id: 'device.appUsage.empty.body', defaultMessage: 'Pick a longer range.' },
  tableLabel: { id: 'device.appUsage.table', defaultMessage: 'Time per app' },
  colApp: { id: 'device.appUsage.column.app', defaultMessage: 'App' },
  colPackage: { id: 'device.appUsage.column.package', defaultMessage: 'Package' },
  colTime: { id: 'device.appUsage.column.time', defaultMessage: 'Time' },
  colShare: { id: 'device.appUsage.column.share', defaultMessage: 'Share' },
});

const daysMessage = defineMessage<{ days: number }>({ id: 'device.appUsage.range.days', defaultMessage: '{days} days' });
const timeMessage = defineMessage<{ hours: number; minutes: number }>({
  id: 'device.appUsage.time',
  defaultMessage: '{hours, plural, =0 {{minutes} min} other {{hours} h {minutes} min}}',
});
const summaryMessage = defineMessage<{ time: string; day: string }>({
  id: 'device.appUsage.summary',
  defaultMessage: '{time} in total · up to {day}',
});
const shareMessage = defineMessage<{ share: number }>({
  id: 'device.appUsage.share',
  defaultMessage: '{share, number, ::percent} of the time',
});
const noAccessMessage = defineMessage<{ command: string; code: MessageTag }>({
  id: 'device.appUsage.noAccess.body',
  defaultMessage:
    'Give the MDMesh agent usage access on the phone: open the agent’s status screen and tap Grant usage access, or run <code>{command}</code> from a computer. The last week shows up with the phone’s next check-in.',
});

/** The ranges offered, in days ending with the phone's last reported day. */
const RANGES = [1, 7, 30, 90] as const;
type Range = (typeof RANGES)[number];

const GRANT_COMMAND = 'adb shell appops set com.mdmesh.agent GET_USAGE_STATS allow';

/**
 * Each app's foreground time over the phone's last days, most used first, from what its agent reports on check-in.
 * Names come from the device's latest app scan; an app it didn't list shows its package name.
 */
export function AppUsageTab({ number, history }: { number: string; history: readonly CommandHistoryItem[] }) {
  const intl = useIntl();
  const titleId = useId();
  const [range, setRange] = useState<Range>(7);
  const [reloads, setReloads] = useState(0);
  const [usage, setUsage] = useState<AppUsage | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const labels = useMemo(() => labelsByPackage(latestScan(history)?.apps), [history]);

  useEffect(() => {
    const controller = new AbortController();
    setLoading(true);
    setError(null);
    getAppUsage(number, range, controller.signal).then(
      (u) => {
        if (controller.signal.aborted) return;
        setUsage(u);
        setLoading(false);
      },
      (e: unknown) => {
        if (controller.signal.aborted) return;
        setError(e instanceof Error ? e.message : String(e));
        setLoading(false);
      },
    );
    return () => controller.abort();
  }, [number, range, reloads]);

  const time = (seconds: number) => intl.formatMessage(timeMessage, hoursAndMinutes(seconds));
  const apps = usage?.apps ?? [];
  const total = totalSeconds(apps);
  const columns: ReadonlyArray<Column<AppUsageTotal>> = [
    { key: 'app', header: intl.formatMessage(appUsageMessages.colApp), cell: (a) => labels.get(a.packageName) ?? a.packageName },
    { key: 'pkg', header: intl.formatMessage(appUsageMessages.colPackage), cell: (a) => a.packageName, mono: true },
    { key: 'time', header: intl.formatMessage(appUsageMessages.colTime), cell: (a) => time(a.foregroundSeconds) },
    {
      key: 'share',
      header: intl.formatMessage(appUsageMessages.colShare),
      cell: (a) => {
        const percent = sharePercent(a.foregroundSeconds, total);
        return (
          <ProgressBar
            value={percent}
            tone="ink"
            label={intl.formatMessage(shareMessage, { share: percent / 100 })}
          />
        );
      },
    },
  ];
  const rangeOptions = RANGES.map((days) => ({
    value: days,
    label: days === 1 ? intl.formatMessage(appUsageMessages.today) : intl.formatMessage(daysMessage, { days }),
  }));

  return (
    <Card padding="list" clip aria-labelledby={titleId} className="v2-device-apps">
      <CardHeader
        inset
        spacing={8}
        title={intl.formatMessage(appUsageMessages.title)}
        titleId={titleId}
        subtitle={intl.formatMessage(appUsageMessages.subtitle)}
        actions={
          <>
            <Segmented
              size="sm"
              aria-label={intl.formatMessage(appUsageMessages.range)}
              options={rangeOptions}
              value={range}
              onChange={setRange}
            />
            {usage?.lastDay && apps.length ? (
              <span className="v2-device-meta">
                {intl.formatMessage(summaryMessage, {
                  time: time(total),
                  day: intl.formatDate(`${usage.lastDay}T00:00:00`, { day: 'numeric', month: 'short' }),
                })}
              </span>
            ) : null}
            <Button size="sm" icon={<IconSync />} disabled={loading} onClick={() => setReloads((n) => n + 1)}>
              <FormattedMessage {...appUsageMessages.refresh} />
            </Button>
          </>
        }
      />
      {error || (usage && !usage.reported) ? (
        <div className="v2-device-apps__body">
          {error ? (
            <ErrorState
              thing={intl.formatMessage(appUsageMessages.thing)}
              detail={error}
              onRetry={() => setReloads((n) => n + 1)}
              retrying={loading}
            />
          ) : null}
          {usage && !usage.reported && usage.lastDay ? (
            <Callout tone="info" icon={<IconInfo />}>
              <FormattedMessage {...appUsageMessages.stopped} />
            </Callout>
          ) : null}
        </div>
      ) : null}
      {!usage && !error ? (
        <SkeletonRows compact count={5} label={intl.formatMessage(appUsageMessages.loading)} />
      ) : usage && !usage.lastDay ? (
        <div className="v2-device-cmds__empty">
          {usage.reported ? (
            <EmptyState bare icon={<IconClock />} title={intl.formatMessage(appUsageMessages.waitingTitle)}>
              <FormattedMessage {...appUsageMessages.waitingBody} />
            </EmptyState>
          ) : (
            <EmptyState bare icon={<IconClock />} title={intl.formatMessage(appUsageMessages.noAccessTitle)}>
              {intl.formatMessage(noAccessMessage, {
                command: GRANT_COMMAND,
                code: (chunks: ReactNode[]) => <code>{chunks}</code>,
              })}
            </EmptyState>
          )}
        </div>
      ) : usage && apps.length === 0 ? (
        <div className="v2-device-cmds__empty">
          <EmptyState bare icon={<IconClock />} title={intl.formatMessage(appUsageMessages.emptyTitle)}>
            <FormattedMessage {...appUsageMessages.emptyBody} />
          </EmptyState>
        </div>
      ) : usage ? (
        <Table
          aria-label={intl.formatMessage(appUsageMessages.tableLabel)}
          columns={columns}
          rows={apps}
          rowKey={(a) => a.packageName}
          minWidth={560}
        />
      ) : null}
    </Card>
  );
}
