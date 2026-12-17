# GamePlan backlog

Ideas we might build eventually. Nothing here is committed to yet.

## Prestige

Once you reach the max level (currently 50, set in `ExpSystem.MaxLevel`), you can choose to
"prestige": go back to level 1 in exchange for something permanent.

- A prestige badge or star shown next to your level, counting how many times you've prestiged
- Possible rewards:
  - Faster progress, e.g. a small EXP bonus for each prestige
  - Special skins that can only be unlocked by prestiging (alongside the level-based ones in `SkinManager`)
- Questions to settle:
  - What carries over (skins already unlocked, streaks, completed history) and what resets?
  - Should the EXP bonus have a cap?

## Avatar ideas (avatars themselves are built: see `Avatar`, `AvatarArt`, `AvatarView`)

- A prestige look: add a 6th stage (see `Avatar.STAGE_LEVELS`) unlocked by prestige
  instead of level (e.g. a golden or "shiny" version, or a star badge)
- More avatars: Cat, Owl and Fox were on the shortlist
- Accessories (hats, pets) bought in the Shop that work on any avatar
