// Weather for Aura Home widgets: Open-Meteo (free, no key, no location permission — the user names a city).
import type { Ionicons } from '@expo/vector-icons';
import type React from 'react';

type IconName = React.ComponentProps<typeof Ionicons>['name'];

export interface Place {
  name: string;
  lat: number;
  lon: number;
}

export interface Weather {
  temp: number;
  high: number;
  low: number;
  text: string;
  icon: IconName;
  at: number;
}

export const DEFAULT_PLACE: Place = { name: 'Darjeeling', lat: 27.041, lon: 88.2663 };

/** WMO weather codes → words and an icon. */
export function describe(code: number, isDay: boolean): { text: string; icon: IconName } {
  if (code === 0) return { text: isDay ? 'clear sky' : 'clear night', icon: isDay ? 'sunny-outline' : 'moon-outline' };
  if (code <= 2) return { text: 'partly cloudy', icon: isDay ? 'partly-sunny-outline' : 'cloudy-night-outline' };
  if (code === 3) return { text: 'overcast', icon: 'cloud-outline' };
  if (code === 45 || code === 48) return { text: 'mist', icon: 'cloud-outline' };
  if (code >= 51 && code <= 57) return { text: 'drizzle', icon: 'rainy-outline' };
  if (code >= 61 && code <= 67) return { text: code >= 65 ? 'heavy rain' : 'light rain', icon: 'rainy-outline' };
  if (code >= 71 && code <= 77) return { text: 'snow', icon: 'snow-outline' };
  if (code >= 80 && code <= 82) return { text: 'rain showers', icon: 'rainy-outline' };
  if (code >= 85 && code <= 86) return { text: 'snow showers', icon: 'snow-outline' };
  if (code >= 95) return { text: 'thunderstorm', icon: 'thunderstorm-outline' };
  return { text: 'fair', icon: 'partly-sunny-outline' };
}

export async function findPlace(query: string): Promise<Place | null> {
  const r = await fetch(`https://geocoding-api.open-meteo.com/v1/search?count=1&language=en&name=${encodeURIComponent(query.trim())}`);
  const j = await r.json();
  const hit = j?.results?.[0];
  return hit ? { name: hit.name, lat: hit.latitude, lon: hit.longitude } : null;
}

export async function fetchWeather(p: Place): Promise<Weather | null> {
  const url =
    `https://api.open-meteo.com/v1/forecast?latitude=${p.lat}&longitude=${p.lon}` +
    '&current=temperature_2m,weather_code,is_day&daily=temperature_2m_max,temperature_2m_min&forecast_days=1&timezone=auto';
  const r = await fetch(url);
  const j = await r.json();
  if (!j?.current) return null;
  const d = describe(j.current.weather_code, j.current.is_day === 1);
  return {
    temp: Math.round(j.current.temperature_2m),
    high: Math.round(j.daily?.temperature_2m_max?.[0] ?? j.current.temperature_2m),
    low: Math.round(j.daily?.temperature_2m_min?.[0] ?? j.current.temperature_2m),
    ...d,
    at: Date.now(),
  };
}

/** Seasons as they are felt in the eastern Himalaya / India. */
export function seasonOf(d: Date) {
  const m = d.getMonth();
  if (m === 11 || m <= 1) return 'Winter';
  if (m <= 3) return 'Spring';
  if (m <= 5) return 'Summer';
  if (m <= 8) return 'Monsoon';
  return 'Autumn';
}

export function greetingOf(d: Date) {
  const h = d.getHours();
  if (h < 5) return 'Good night';
  if (h < 12) return 'Good morning';
  if (h < 17) return 'Good afternoon';
  if (h < 21) return 'Good evening';
  return 'Good night';
}
