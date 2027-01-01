# insert-brain

A small neural network that learns to play Super Mario Bros. from zero. Plain Java, on the CPU, inside [an emulator that is also written in Java](https://github.com/omatheusmesmo/selfmat-nes).

**The goal:** turn the console on and touch nothing. The network chooses the game in the first menu, presses Start at the title and plays until it passes level 1-1.

> **Status:** the best champion finishes the level in 13 of 100 runs, so it is not passed yet. The [experiments](experiments) say where it is.

## How it works

- **No machine learning library.** The network has 4,264 weights in one `float[]`. It begins with random numbers.
- **It learns by evolution.** Many networks play, the best ones have slightly changed copies, and the others go away. Nobody shows it how to play.
- **It reads the memory of the game**, not the picture: the blocks around Mario, the nearest enemies and his speed.
- **It cannot learn a sequence of buttons by heart.** Each try begins after a random wait, and one in ten decisions is ignored.
- **The exam is separate from the training.** It uses random numbers that no training ever saw.

[How the training works and why](docs/methodology.md) has the details, the papers behind them and what this project does not prove.

[What the literature says about our score](docs/research.md) has the ideas for the next experiments.

## Run it

You need Java 25, Maven and your own cartridge file with Super Mario Bros. and Duck Hunt. This project does not contain any game and does not say where to get one.

Install the emulator from its source, because the release 0.1.0 does not have what the training needs yet:

```shell
git clone https://github.com/omatheusmesmo/selfmat-nes
mvn -f selfmat-nes/pom.xml install -DskipTests
```

Then build this project and train for 5 million frames with the seed 1, which takes about 45 minutes with 4 threads here:

```shell
mvn package dependency:build-classpath -Dmdep.outputFile=target/classpath.txt
MARIO_ROM=my-cartridge.nes scripts/train.sh first 5 1
```

The results go to `runs/first`: what was measured in each generation, the exams, the weights of the champion, and its verdict in 100 complete runs. The script explains its other options, such as the recipe of ideas to use.

## License

[Apache-2.0](LICENSE). Super Mario Bros., Duck Hunt and NES belong to Nintendo, which has nothing to do with this project.
