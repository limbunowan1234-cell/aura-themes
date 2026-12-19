import React from 'react';
import { FlexWidget, SvgWidget, TextWidget } from 'react-native-android-widget';
import {
  arrowSvg, dateLines, shortDate, dialSvg, flourishSvg, greeting, PALETTE, quoteFor, toneColors, wordmarkSvg, type WidgetTone,
} from './design';

export const WIDGET_NAMES = ['AuraGreeting', 'AuraQuote', 'AuraDial', 'AuraSearch'] as const;
export type WidgetName = (typeof WIDGET_NAMES)[number];

interface P { tone: WidgetTone; now: Date }

/** Big two-line greeting with the day and date set small beside it. */
export function GreetingWidget({ tone, now }: P) {
  const c = toneColors(tone);
  const [a, b] = greeting(now);
  const [day, date] = dateLines(now);
  return (
    <FlexWidget
      clickAction="OPEN_APP"
      accessibilityLabel={`${a} ${b}. ${day} ${date}`}
      style={{ height: 'match_parent', width: 'match_parent', flexDirection: 'row', justifyContent: 'flex-end', alignItems: 'center', paddingHorizontal: 16 }}
    >
      <FlexWidget style={{ flexDirection: 'column', alignItems: 'flex-end', marginRight: 10 }}>
        <TextWidget text={day} style={{ fontSize: 11, color: c.muted, fontWeight: '500' }} />
        <TextWidget text={date} style={{ fontSize: 11, color: c.fg, fontWeight: '700' }} />
      </FlexWidget>
      <FlexWidget style={{ flexDirection: 'column', alignItems: 'flex-end' }}>
        <TextWidget text={a} style={{ fontSize: 28, color: c.fg, fontWeight: '800', letterSpacing: -0.02 }} />
        <TextWidget text={b} style={{ fontSize: 28, color: c.fg, fontWeight: '800', letterSpacing: -0.02 }} />
      </FlexWidget>
    </FlexWidget>
  );
}

/** Editorial quote block: rule, quote, flourish, signature and a vertical wordmark. */
export function QuoteWidget({ tone, now }: P) {
  const c = toneColors(tone);
  const q = quoteFor(now);
  return (
    <FlexWidget
      clickAction="OPEN_APP"
      accessibilityLabel={`${q.text.replace('\n', ' ')} — ${q.sign}`}
      style={{ height: 'match_parent', width: 'match_parent', flexDirection: 'row', alignItems: 'center', paddingHorizontal: 16 }}
    >
      <FlexWidget style={{ flex: 1, flexDirection: 'column' }}>
        <FlexWidget style={{ flexDirection: 'row', alignItems: 'center', marginBottom: 8 }}>
          <FlexWidget style={{ width: 22, height: 2, backgroundColor: c.fg }} />
          <TextWidget text="  TODAY" style={{ fontSize: 9, color: c.accent, fontWeight: '700', letterSpacing: 0.2 }} />
        </FlexWidget>
        <TextWidget text={q.text} maxLines={3} style={{ fontSize: 15, color: c.fg, fontWeight: '700', lineHeight: 19 }} />
        <SvgWidget svg={flourishSvg(c.fg)} style={{ width: 120, height: 17, marginTop: 6 }} />
        <TextWidget text={`— ${q.sign}`} style={{ fontSize: 12, color: c.muted, fontStyle: 'italic', fontFamily: 'serif', marginTop: 4 }} />
      </FlexWidget>
      <SvgWidget svg={wordmarkSvg(c.fg)} style={{ width: 18, height: 100, marginLeft: 8 }} />
    </FlexWidget>
  );
}

/** Day dial with the date underneath. */
export function DialWidget({ tone, now }: P) {
  const c = toneColors(tone);
  const [day, date] = dateLines(now);
  return (
    <FlexWidget
      clickAction="OPEN_APP"
      accessibilityLabel={`Day dial. ${day} ${date}`}
      style={{ height: 'match_parent', width: 'match_parent', flexDirection: 'column', alignItems: 'center', justifyContent: 'center' }}
    >
      <SvgWidget svg={dialSvg(now, c.fg, c.accent)} style={{ width: 112, height: 112 }} />
      <TextWidget text={shortDate(now)} style={{ fontSize: 10, color: c.fg, fontWeight: '700', letterSpacing: 0.12, marginTop: 6 }} />
    </FlexWidget>
  );
}

/** Pill search bar; opens a web search page in the browser. */
export function SearchWidget({ tone }: Omit<P, 'now'> & { now?: Date }) {
  const pill = tone === 'cream' ? PALETTE.cream : PALETTE.ink;
  const text = tone === 'cream' ? PALETTE.ink : PALETTE.cream;
  return (
    <FlexWidget
      clickAction="OPEN_URI"
      clickActionData={{ uri: 'https://duckduckgo.com/' }}
      accessibilityLabel="Search the web"
      style={{
        height: 'match_parent', width: 'match_parent', backgroundColor: pill, borderRadius: 999,
        flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', paddingLeft: 22, paddingRight: 6,
      }}
    >
      <TextWidget text="Search the web" style={{ fontSize: 14, color: text, fontWeight: '500' }} />
      <SvgWidget svg={arrowSvg(text, pill)} style={{ width: 40, height: 40 }} />
    </FlexWidget>
  );
}

export function renderAuraWidget(name: string, tone: WidgetTone, now = new Date()) {
  switch (name) {
    case 'AuraGreeting':
      return <GreetingWidget tone={tone} now={now} />;
    case 'AuraQuote':
      return <QuoteWidget tone={tone} now={now} />;
    case 'AuraDial':
      return <DialWidget tone={tone} now={now} />;
    case 'AuraSearch':
      return <SearchWidget tone={tone} now={now} />;
    default:
      return <GreetingWidget tone={tone} now={now} />;
  }
}
