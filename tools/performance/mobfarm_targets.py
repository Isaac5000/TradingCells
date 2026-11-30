"""Representative vanilla targets for a mixed 256-farm workload.

XP bounds are based on the pinned Minecraft 26.3 classes, for detached
adult entities without spawned equipment. Creaking is legitimately zero XP.
The slime uses NBT Size=0 (actual size 1), not a randomized spawn size.
These are fixture contracts, not a catalog or an exhaustive loot oracle.
"""
from __future__ import annotations

from dataclasses import dataclass


@dataclass(frozen=True)
class TargetProfile:
    family: str
    entity: str
    min_xp: int
    max_xp: int
    slime_size: int | None = None

    @property
    def state(self) -> dict[str, int]:
        values = {"IsBaby": 0, "Age": 0}
        if self.slime_size is not None:
            values["Size"] = self.slime_size - 1  # vanilla stores size minus one
        return values

    @property
    def state_snbt(self) -> str:
        fields = [f"{k}:{v}b" if k == "IsBaby" else f"{k}:{v}" for k, v in self.state.items()]
        return "{" + ",".join(fields) + "}"

    @property
    def entity_id(self) -> str:
        return "minecraft:" + self.entity

    def accepts_xp(self, kills: int, xp: int) -> bool:
        return kills >= 0 and self.min_xp * kills <= xp <= self.max_xp * kills


# Monster base reward 5; equipment-free fixtures except where a type overrides.
# Animal, WaterAnimal and AgeableWaterCreature return 1 + random.nextInt(3).
PROFILES = (
    TargetProfile("skeleton", "skeleton", 5, 5),
    TargetProfile("zombie", "zombie", 5, 10),
    TargetProfile("raider", "pillager", 5, 5),
    TargetProfile("creeper", "creeper", 5, 5),
    TargetProfile("arthropod", "spider", 5, 5),
    TargetProfile("slime", "slime", 1, 1, slime_size=1),
    TargetProfile("guardian", "guardian", 10, 10),
    TargetProfile("piglin", "piglin", 5, 5),
    TargetProfile("blaze", "blaze", 10, 10),
    TargetProfile("ghast", "ghast", 5, 5),
    TargetProfile("enderman", "enderman", 5, 5),
    TargetProfile("shulker", "shulker", 5, 5),
    TargetProfile("breeze", "breeze", 10, 10),
    TargetProfile("phantom", "phantom", 5, 5),
    TargetProfile("livestock", "pig", 1, 3),
    TargetProfile("fish", "cod", 1, 3),
    TargetProfile("aquatic", "squid", 1, 3),
    TargetProfile("mount", "horse", 1, 3),
    TargetProfile("amphibian", "frog", 1, 3),
    TargetProfile("bee", "bee", 1, 3),
    TargetProfile("creaking", "creaking", 0, 0),
)
BY_FAMILY = {p.family: p for p in PROFILES}
ZOMBIE = BY_FAMILY["zombie"]


def profile_contract() -> list[dict]:
    """Serializable, version-bound target assumptions included in admission evidence."""
    return [{"family": p.family, "entity": p.entity_id, "min_xp": p.min_xp,
             "max_xp": p.max_xp, "state": p.state} for p in PROFILES]


def mixed_targets(origin: tuple[int, int, int], edge: int = 16) -> dict:
    """Deterministic row-major placement; every family gets 12 or 13 farms."""
    if edge * edge < len(PROFILES):
        raise ValueError("Matrix too small to cover representative families")
    x, y, z = origin
    return {
        (x + i % edge, y, z + i // edge): PROFILES[i % len(PROFILES)]
        for i in range(edge * edge)
    }


def module_snbt(profile: TargetProfile) -> str:
    return ('{id:"trading_cells:entity_module",count:1,components:{"minecraft:custom_data":'
            '{TradingCellsEssence:{Type:"' + profile.entity_id + '",State:'
            + profile.state_snbt + '}}}}')
