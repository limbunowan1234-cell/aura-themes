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
