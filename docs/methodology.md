# How the training works, and why

This is the plan that every experiment follows. When an experiment changes the plan, the change and the reason are in the commit and in the diary of that experiment.

## The question

Can a small network learn, from random weights, to go from the power button to the end of level 1-1, on one desktop CPU and with nothing but Java?

It counts as passed when the champion finishes the level in most of the runs of an exam that it never trained on. One lucky run does not count.

## The player

| Part | Choice | Why |
|---|---|---|
| Input | 124 numbers from the memory of the game: a grid of 11 x 9 blocks around Mario, the two nearest enemies, his speed and position, which screen is on, and the previous move | Reading pixels needs a much larger network, and a CPU would spend the training on seeing instead of playing |
| Network | One hidden layer of 32 units with tanh, 4,264 weights | Small enough to be cheaper than the emulator, which is what should limit the speed |
| Output | One of eight moves: nothing, Start, Select, walk, run, jump, running jump, back | Down is missing on purpose, so no pipe can be used as a shortcut |
| Pace | One decision every 4 frames, 15 per second | Repeating a move for some frames is common practice in work on Atari games [3], and 4 is a usual number |
| Buttons | In the level, A goes up for one frame when Mario stands still and the move before was a jump too. Start and Select only work in the menus | The game jumps when the button goes down, so holding it in front of a wall does nothing, and Start stops the game |

The network does not see the picture. It gets numbers that a person would have to work out from the screen, and this makes the task easier. Any comparison with projects that learn from pixels has to say so.

## The teacher

A genetic algorithm over the weights [1]. In each generation:

1. every network plays the menus once and the level twice;
2. the best ones stay as they are (the elite);
3. the others are replaced by changed copies of the best eighth, 30% of them with whole hidden units from a second parent.

Each child draws how many weights change and by how much, over orders of magnitude, so there is no schedule to tune.

Evolution was chosen over methods with gradients, such as PPO [9], for three reasons: it needs no backpropagation and so no library, it uses many cores with little coordination [2], and only the total score of a try matters, so it does not need to know which button deserved the praise. The price is that it needs more games. PPO is the plan B, if evolution stops getting better.

### The score

This is the first one, `plain`. [The research](research.md) found mistakes in it, and the recipes there change it.

- Level: the furthest position in pixels, 1,000 more for the pole, minus 0.1 per frame.
- Menus: 200 for each screen left behind, minus 0.1 per frame.

Networks are ranked by the number of screens they left behind, and by this score only among equals. At first the sum alone decided, and in [experiment 003](../experiments/003-five-recipes) whole populations forgot the menus, because the level paid more.

Evolution is known for finding holes in a score [7]. Known ones that are closed: standing still ends a try after three seconds without a new furthest position, and going back and forth earns nothing, because only the furthest position counts.

### Starting in the middle

The level is trained from a saved state of the console, so no time goes to the seconds before it. The menus are trained from the power button, like the exam. Until experiment 003 they began at the finished picture of the selection, and some networks that knew it were lost from the power button. Going back to a saved state is a known shortcut for games that are hard to explore [8]. The exam has no such help: it begins at the power button.

## Rules against fooling ourselves

1. **No memorising.** The console does exactly the same for the same buttons, so a network could learn one sequence by heart. Each try begins after a random wait of 0 to 31 frames, much like the random start of up to 30 frames in [1], and each decision has a chance of 10% to be ignored, which keeps the previous move. The second one is the idea of the "sticky actions" [3], but **milder than what that paper recommends**: it uses 25%, drawn in each frame, and here it is 10%, drawn once per decision of 4 frames. The final exam should also report the stricter setting.
2. **Same luck for everyone.** In a generation all networks meet the same waits and the same draws for ignored decisions, so a difference between two scores says more about the networks. The next generation gets new ones.
3. **A separate exam.** Every 5 generations the best network plays 20 complete runs from the power button, with random numbers from a seed that no training uses. The numbers of the training are never reported as results.
4. **The champion is chosen with the exam, so the exam is a little kind to it.** So each training ends with a verdict: 100 complete runs of the champion with random numbers that nothing else uses.
5. **More than one training.** A single seed can be lucky [4]. The final claim needs several, with all of them shown and an interval instead of only an average [5].
6. **Everything is written down.** Configuration, seed, commit, hash of the cartridge and the measures of each generation, including the runs that failed [4, 6].
7. **Results on the complete emulator.** Training may use faster modes of the emulator. The exam does not.

## Known weak points

- Two tries of the level per network are few, so a lucky network can rank above a better one. The authors of [1] play the best ones again, 30 times each, before they choose the elite. We tried it with 6 more tries for the 16 best ones, and in [experiment 004](../experiments/004-five-recipes-again) it got less far with all three seeds, so it is out again.
- The exam always uses the same 20 draws, so champions can be compared with each other, but it is chosen again and again with the same questions. That is why rule 4 exists.
- Until [experiment 005](../experiments/005-four-times-longer) a finished level in the exam counted more than any distance, and one lucky run in 20 kept a champion with half the distance of later networks. Since then the champion is the one with the best mean distance, where each finished run adds 1,000 pixels to its own distance. The 1,000 is a choice, about a third of the level, and nobody measured other values.
- We help the network with the buttons. Until experiment 005 it could hold the jump button in front of a wall, or stop the game, and the time ran out. Both looked like a failure to learn. A network that got the state of the button and a move to let it go could learn this alone, and we did not try it.

## What this does not show

- That the network can play other levels. It trains and is examined on the same one.
- That Java is faster than something else. No other language is measured here.
- Anything about learning from pixels.

## Who did it before

Teaching a machine to play this game is not new. [SuperMarioBros-AI](https://github.com/Chrispresso/SuperMarioBros-AI) by Chrispresso (Python) also evolves a small network that reads blocks from memory, and it finished 1-1. It is the closest relative and the proof that the idea can work. [gym-super-mario-bros](https://github.com/Kautenja/gym-super-mario-bros) and [Super-mario-bros-PPO-pytorch](https://github.com/vietnh1009/Super-mario-bros-PPO-pytorch) are the usual starting points for learning from pixels. The addresses of the memory come from the disassembly of the game by doppelganger. No code was copied from any of them.

What is different here: the emulator, the network and the training are all Java and run in the same process, and the menus are part of the task.

## Papers

1. Such et al., 2017. [Deep Neuroevolution: Genetic Algorithms Are a Competitive Alternative for Training Deep Neural Networks for Reinforcement Learning](https://arxiv.org/abs/1712.06567)
2. Salimans et al., 2017. [Evolution Strategies as a Scalable Alternative to Reinforcement Learning](https://arxiv.org/abs/1703.03864)
3. Machado et al., 2017. [Revisiting the Arcade Learning Environment: Evaluation Protocols and Open Problems for General Agents](https://arxiv.org/abs/1709.06009)
4. Henderson et al., 2017. [Deep Reinforcement Learning that Matters](https://arxiv.org/abs/1709.06560)
5. Agarwal et al., 2021. [Deep Reinforcement Learning at the Edge of the Statistical Precipice](https://arxiv.org/abs/2108.13264)
6. Patterson et al., 2023. [Empirical Design in Reinforcement Learning](https://arxiv.org/abs/2304.01315)
7. Lehman et al., 2018. [The Surprising Creativity of Digital Evolution](https://arxiv.org/abs/1803.03453)
8. Ecoffet et al., 2019. [Go-Explore: a New Approach for Hard-Exploration Problems](https://arxiv.org/abs/1901.10995)
9. Schulman et al., 2017. [Proximal Policy Optimization Algorithms](https://arxiv.org/abs/1707.06347)
