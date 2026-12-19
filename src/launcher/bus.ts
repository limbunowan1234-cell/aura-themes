// Tells the launcher screen the HOME button was pressed while it is already showing.
type Fn = () => void;
const listeners = new Set<Fn>();

export const homeBus = {
  on(fn: Fn) {
    listeners.add(fn);
    return () => {
      listeners.delete(fn);
    };
  },
  emit() {
    listeners.forEach((fn) => fn());
  },
};

/** The first screen asks this once: true when Android opened Aura through the HOME button. */
let homeLaunchConsumed = false;
export function consumeHomeLaunch(check: () => boolean) {
  if (homeLaunchConsumed) return false;
  homeLaunchConsumed = true;
  return check();
}
