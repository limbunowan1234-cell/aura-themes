import 'expo-router/entry';
import { Platform } from 'react-native';

if (Platform.OS === 'android') {
  // Home-screen widgets render in a headless JS task, outside the React tree.
  const { registerWidgetTaskHandler } = require('react-native-android-widget');
  const { widgetTaskHandler } = require('./src/widgets/widget-task-handler');
  registerWidgetTaskHandler(widgetTaskHandler);
}
