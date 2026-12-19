import AsyncStorage from '@react-native-async-storage/async-storage';
import type { WidgetTaskHandlerProps } from 'react-native-android-widget';
import { renderAuraWidget } from './AuraWidgets';
import { WIDGET_TONE_KEY, type WidgetTone } from './design';

export async function readWidgetTone(): Promise<WidgetTone> {
  try {
    const v = await AsyncStorage.getItem(WIDGET_TONE_KEY);
    return v === 'ink' ? 'ink' : 'cream';
  } catch {
    return 'cream';
  }
}

/** Runs headless on Android whenever a widget is added, updated, resized or tapped. */
export async function widgetTaskHandler(props: WidgetTaskHandlerProps) {
  const { widgetInfo, widgetAction, renderWidget } = props;
  if (widgetAction === 'WIDGET_DELETED') return;
  const tone = await readWidgetTone();
  renderWidget(renderAuraWidget(widgetInfo.widgetName, tone));
}
