import AsyncStorage from '@react-native-async-storage/async-storage';
import { Platform } from 'react-native';
import { requestPinWidget, requestWidgetUpdate } from 'react-native-android-widget';
import { renderAuraWidget, WIDGET_NAMES } from './AuraWidgets';
import { WIDGET_TONE_KEY, type WidgetTone } from './design';

/** Saves the tone and redraws every Aura widget already on the home screen. */
export async function setWidgetTone(tone: WidgetTone) {
  await AsyncStorage.setItem(WIDGET_TONE_KEY, tone);
  if (Platform.OS !== 'android') return;
  await Promise.all(
    WIDGET_NAMES.map((widgetName) =>
      requestWidgetUpdate({ widgetName, renderWidget: () => renderAuraWidget(widgetName, tone) }).catch(() => {}),
    ),
  );
}

/** Asks the launcher to add the widget. `true` only means the launcher showed its prompt. */
export async function pinWidget(widgetName: string) {
  if (Platform.OS !== 'android') return false;
  try {
    return await requestPinWidget({ widgetName });
  } catch {
    return false;
  }
}
