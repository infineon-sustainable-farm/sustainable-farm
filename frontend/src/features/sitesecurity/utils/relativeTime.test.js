import { describe, expect, it } from "vitest";
import { relativeTime } from "./relativeTime";

const NOW = Date.parse("2026-11-30T12:00:00Z");

describe("relativeTime", () => {
  it("reads the time since an instant in the language of the screen", () => {
    expect(relativeTime("2026-11-30T11:50:00Z", "en", NOW)).toBe("10 minutes ago");
    expect(relativeTime("2026-11-30T10:00:00Z", "fr", NOW)).toBe("il y a 2 heures");
    expect(relativeTime("2026-11-29T12:00:00Z", "de", NOW)).toBe("gestern");
  });

  it("reads under a minute as now, and nothing as nothing", () => {
    expect(relativeTime("2026-11-30T11:59:40Z", "en", NOW)).toBe("now");
    expect(relativeTime(null, "en", NOW)).toBeNull();
    expect(relativeTime("not a date", "en", NOW)).toBeNull();
  });
});
