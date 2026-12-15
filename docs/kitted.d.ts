/** The global Kitted, in ModJS server and startup scripts. */
declare const Kitted: {
  on(event: "equip" | "unequip" | "tick" | "can_equip" | "visual", callback: (event: KittedEvent) => void): boolean;
  /** Drops everything this script environment registered. */
  clear(): void;
  addSlot(id: string, size: number, priority?: number): void;
  addModifier(
    item: string,
    attribute: string,
    name: string,
    amount: number,
    operation: "add_value" | "add_multiplied_base" | "add_multiplied_total",
  ): void;
  slots(): string[];
  slotSize(slot: string): number;
  equipped(player: unknown, slot: string): unknown[];
  isEquipped(player: unknown, item: string): boolean;
  setEquipped(player: unknown, slot: string, index: number, stack: unknown): boolean;
  visualMode(player: unknown, part: "head" | "chest" | "legs" | "feet"): "armor" | "clothing" | "hidden";
  setVisualMode(player: unknown, part: "head" | "chest" | "legs" | "feet", mode: "armor" | "clothing" | "hidden"): void;
};

interface KittedEvent {
  player(): unknown;
  slot(): string;
  index(): number;
  stack(): unknown;
  item(): string;
  /** Only can_equip listens to this. */
  cancel(): void;
  isCancelled(): boolean;
}
