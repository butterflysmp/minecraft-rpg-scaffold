# PLAYTEST: things to see or feel, one line each (gate-tiers.md section 2)

Ben tries each when he is next on; what he reports comes back as an ordinary change.

- (Catalogue, #411-#419) Open `/catalogue` and the hub's Catalogue button; check that things you haven't found read "???".
- (Catalogue) Pick up a new piece of gear and look for the chat line "Added to your Catalogue: …".
- (Catalogue) Click a found item: a crafted one shows its recipe, a netherite piece its smithing inputs.
- (Catalogue) Step each filter with left and right clicks.
- (Catalogue, F3) Open `/catalogue` and check that each "???" is dyed by its rarity and names its rarity and type.
- (Pylons, #421-#424) Open the Nexus and click Rifts and Pylons (or `/rifts`). Place a pylon, walk away, click it in the list and stand still for 15 seconds; try moving, or taking a hit, during the countdown.
- (Pylons) With someone in your party, check that you each see the other's pylon in the list.
- (Pylons) With the pack off, a pylon should show as a stretched purple-and-black cube.
- (Pylons, fixed facing) Place a pylon, then walk around it: the frame stays still, its lit face square to where you stood when you placed it, and from the side it is a thin dark edge; only the name above it turns to face you.
- (Wither Rot, #428-#430) Wear 2 pieces of Wither Rot (`/rpg give wither_rot_helmet` and `wither_rot_chestplate`) and let a hostile mob come at you. Every 15 s a dark bolt should leave your chest, hit it, and jump to up to 4 more mobs near it. With all 4 pieces it should reach further (12 blocks) and come every 10 s. Does it feel right? Is the bolt readable?
- (Wither Rot) Hit a mob that is not chasing you, and stand still: the next strike should take it.
- (Login health, the stack on #431) Log out hurt, then log back in: you should arrive with the health you left with, not 100. Then die and respawn: are you at full (your whole bar, not 100)? Watch the bar as you log in for a flicker.
- (Login mana, the stack on #446) Spend some mana, log out, and log back in: you should arrive with the mana you left with, not full. Then die and respawn: are your mana and your health both full (your whole bars, including any Mana Bank)?
- (Paper 26.3, the stack #436-#443) Look at your sidebar on the right of the screen: every line there as it was on 26.1.2, none missing, none doubled, colours as before.
- (Paper 26.3) Hold each of your own weapons and tools in turn, in first person and in third person (F5): each should show its own model, not a purple-and-black cube or a plain vanilla item.
- (Paper 26.3) Hold a sword and keep the left button held down in the air, then while hitting a mob, then while breaking a block: one swing from one press in the air and at a mob, and a held button on a block keeps swinging, as on 26.1.2. Does it feel the same?
- (Paper 26.3) Stand well back (more than 32 blocks) from a mob that shoots a beam or a trail, and from a pylon's or a tome's effects: they should still draw, as they did on 26.1.2.
- (Paper 26.3, the dragon fight, #445) After you kill the dragon, watch it: it should fly to the middle of the arena floor without hurting or pushing you, and die there. Tell us if it looks wrong for an arena with no podium.
- (Ranger rework, the stack #454-#461) Draw the Short Bow (`/rpg give short_bow`, reload it first) and hold it: its bow picture finishes pulling at 0.6 s and the shot is full power then, but your arm and the zoom keep going until 1.0 s, as vanilla's do. Same with the Withered Shortbow at 0.8 s. Does a fast bow feel right like that?
- (Ranger rework) Carry some arrows and right-click the Crossbow: does it flicker into a charge pose for a moment before the shot? Then with no arrows on you.
- (Ranger rework) Reload a bow with only 3 arrows on you: it should load 3 and take all 3. Then with none: it should refuse and tell you.
- (Ranger rework) Draw the Dragon's Plume and let go early: the shot is weaker and slower, and now it homes and makes the full-draw sound. Does it feel right?
- (Ranger rework) With the pack off, the Short Bow and the Withered Shortbow should show as a purple-and-black cube; the Bow and the Dragon's Plume as plain vanilla bows.
- (Ranger rework, the amendment #462-#466) Shoot the Bow and the Crossbow at something far off (30 blocks and more): the arrow should drop and slow like a vanilla arrow does, not fly flat and far.
- (Ranger rework) Hover a bow: it shows "Draw Time"; hover a crossbow and open /rpg stats with it held: "Magazine Size".
- (Slingshot, the stack #468-#475) `/rpg give slingshot`, hold an iron nugget in your off hand, and hold right-click: does the wind-up look like a slingshot pulling back over 0.6 s (the frames are a placeholder, the vanilla bow's), and does letting go early shoot nothing?
- (Slingshot) Shoot each ammunition in turn (gold, copper and iron nuggets, an egg, a snowball, an amethyst shard, flint): gold should fly slowest and flint fastest. Does each one's flight feel right, and does each look like itself in the air?
- (Slingshot) Put a dye in your off hand and shoot a sheep: its wool should take the dye's colour, and the sheep should take no damage and not run. Then with the dye only in your hotbar: nothing should fire.
- (Slingshot) Carry no ammunition and wind up fully: you get a gray line telling you so, and nothing is spent.
- (Slingshot, the grid rule) The Slingshot is crafted at a crafting table. Lay its recipe (string top right, stick bottom left, leather bottom right) in your own inventory's 2x2 grid: the result slot stays empty and nothing is used up. At a table it makes the Slingshot.
- (Slingshot) With the pack off, the Slingshot should show as a purple-and-black cube.
- (Slingshot, plain ammunition) Type `/rpg critchance 0.1` (it gives you a gold nugget that is ours), put it in your hotbar to the left of some plain iron nuggets, empty your off hand, and shoot: the iron is shot and the gold nugget is never touched. Only an item with none of our data on it is ever shot.
- (Slingshot, its tooltip) Hover the Slingshot: under "Ranged Damage" it should read "Attack Speed: 0.6".
- (Dev bow, S11) `/rpg give dev_long_bow`, reload it, and draw: the shot is full power at 2 s. Does a 2-second draw feel better than the 1-second Bow? (It is a dev item: not craftable, not in the Catalogue.)
- (Nexus, S9) Nexus Settings has no on/off switch for the star now; the star is always there.
