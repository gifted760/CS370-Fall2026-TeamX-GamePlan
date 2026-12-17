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

## Avatars

An avatar shown next to the level ring in the header.

- Unlocked as you play (by level, or bought in the Shop)
- It levels up or "evolves" every X levels and changes how it looks
- Could tie in with prestige, e.g. a special evolution or look after a prestige
- Questions to settle:
  - Where does the art come from: drawn, generated from simple shapes, or icon-based?
  - How many evolution stages, and every how many levels?
