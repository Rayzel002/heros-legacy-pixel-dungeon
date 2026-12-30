# Labyrinth PD (working name)

A personal, work-in-progress fork of [Shattered Pixel Dungeon](https://shatteredpixel.com/shatteredpd/) by Evan Debenham, which is itself based on [Pixel Dungeon](https://github.com/00-Evan/pixel-dungeon-gradle) by [Watabou](https://watabou.itch.io/).

This is not Shattered Pixel Dungeon and is not made or endorsed by its developer. If you want the real game, get it from [ShatteredPixel.com](https://shatteredpixel.com/shatteredpd/) or the [upstream repository](https://github.com/00-Evan/shattered-pixel-dungeon).

## What this fork changes

Shattered is a traditional roguelike: every run starts from nothing. This fork tries a different game on the same dungeon: expeditions from a town with one hero who persists until the town falls.

- A town on the surface, with dives into Shattered's dungeon and a return home.
- One hero's life is the run. Death costs ground instead of ending the save at once.
- Essences taken from monsters, and hand-made boss fights against sacred beasts.

It is an experiment and is unfinished. Things change often, saves break, and nothing here is balanced yet. There are no releases.

## How this fork is made (use of AI)

This fork is built with heavy use of generative AI (Claude Code). The code, text and pixel art in the fork's own additions are AI-assisted. I direct the work, play every build and decide what stays.

About me: I am a programmer, not a game developer. I have a software background and university-level Java, but no experience making games or drawing. I had ideas I wanted to try on a game I enjoy, and AI is what lets me build a version I can actually play and test.

Shattered Pixel Dungeon itself uses no generative AI, and its developer asks people making their own versions not to use it. I want to be plain that this fork goes against that request. Because of it:

- Please do not contact Shattered's developer about this fork, for help or for bugs. Everything here is my responsibility.
- Nothing in this fork should be taken as his work or as reflecting his views.
- If AI-made work is something you avoid, this fork is not for you, and that is a fair choice.

## Credits and licence

All credit for Shattered Pixel Dungeon goes to Evan Debenham, and for the original Pixel Dungeon to Oleg Dolya (Watabou). Their credits stay in the game. Tile sheets from [Remixed Dungeon](https://github.com/NYRDS/remixed-dungeon) (NYRDS, GPL-3.0) were used as references for some town art.

This fork is licensed under the GPLv3, the same as upstream. See [LICENSE.txt](LICENSE.txt).

## Contact

Bug reports and questions about this fork: [open an issue here](https://github.com/Rayzel002/labyrinth-pd/issues). Pull requests are not accepted for now.

## Building

The build steps are unchanged from upstream. See the guides in `/docs`, written by Shattered's developer:
- [Quick Setup (desktop only)](docs/quick-setup.md)
- [Getting Started](docs/getting-started.md)
  - [Compiling for Desktop Platforms](docs/compiling-for-desktop.md)
  - [Compiling for Android](docs/compiling-for-android.md)
  - [Compiling for iOS](docs/compiling-for-ios.md)
