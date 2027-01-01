# What the literature says about our score, and what we will try

Written on 30 December 2026, while experiment 002 was running and stuck. At that point its best networks reached about 950 pixels in training, but the exam gave a mean of only 706, against about 3,160 for the pole.

## What is wrong today

1. **Luck becomes a parent.** A network plays the level twice, and the best of 64 noisy scores is usually a lucky one. The champion of generation 5 ended 30 more tries anywhere from the first enemy, at about 300, to 749.
2. **Dying quickly pays.** Time costs 0.1 per frame also in a try that fails. Two networks stop at the same pipe, and the one that throws itself at an enemy gets up to 18 points more than the one that keeps trying for three seconds. Time should only matter between two finished tries.
3. **The score and the exam want different things.** A network that always dies at 3,000 scores 3,000. One that finishes a quarter of its tries and dies at 700 in the others scores about 1,565, and it is the one that we want. The bonus for the pole has to be worth more than the distance that is lost on the way to learning it.
4. **One path wins too early.** All parents come from the eight best scores, so the population soon has one way of playing, with its one way of failing.

## What others found

| Paper | What they did | What it means here |
|---|---|---|
| [Such et al., 2017](https://arxiv.org/abs/1712.06567) | Play the 10 best networks of each generation 30 more times and choose the elite by the mean, counting those frames as training | A final among the best before anyone becomes a parent |
| [Ng, Harada and Russell, 1999](http://luthuli.cs.uiuc.edu/~daf/courses/Games/AIpapers/ml99-shaping.pdf) | Show how helpful extra rewards change what is optimal: a bicycle agent that was paid for riding towards the goal learned to ride in circles. Rewards built from the difference of a potential avoid it | Distance is a guide, and finishing is the goal. A guide must never be worth more than the goal |
| [Lehman and Stanley, 2011](https://gwern.net/doc/reinforcement-learning/exploration/2011-lehman.pdf) | On a deceptive maze, rewarding the distance to the goal solved 3 of 40 runs, random selection 4, and rewarding only new behaviour 39 | Getting stuck at a pipe is a small version of that maze. If the score stops helping, look for something different and not for something better |
| [Conti et al., 2017](https://arxiv.org/abs/1712.06560) | Mix score and novelty by rank, and give novelty more weight only while the score does not improve | The cheap way to use novelty: only when stuck |
| [Boldi et al., 2023](https://arxiv.org/abs/2311.02283) | Split one score into many and choose parents with lexicase selection, which looks at them one by one in random order. It keeps specialists alive | The network that is best at one pipe becomes a parent, even if it is bad elsewhere |
| [Salimans and Chen, 2018](https://arxiv.org/abs/1812.03381) | Begin each try at a moment of a recorded run, first near its end, and move the start back once the agent does well from there | Practise the hard part without replaying the easy one each time |
| [Ecoffet et al., 2019](https://arxiv.org/abs/1901.10995) | Remember the places that were reached, go back to them and explore from there | The start states can come from our own networks, so nobody has to show them how to play |

The closest project, [SuperMarioBros-AI](https://github.com/Chrispresso/SuperMarioBros-AI), shows a network that finishes 1-1 in generation 258, with a population of about 100. Its score is `distance^1.8 - frames^1.5`, plus 1,000,000 for winning. So the bonus of the goal is far above everything else there, and a hundred generations without a finish are nothing strange.

## What we will try

Each recipe adds one change to the one before it. All of them play the same number of frames, which is fairer than the same time on a busy computer, and all meet the same three seeds. At the end the champion plays 100 complete runs with random numbers that nothing else used, and only that verdict is compared.

| Recipe | Change | We expect |
|---|---|---|
| `plain` | None, this is what experiments 001 and 002 used | |
| `final` | The 16 best networks play 6 more tries before they become parents | The score of the training gets closer to the exam, and the exam rises more steadily |
| `final,goal` | Time only counts in finished tries, and the pole is worth 10,000 | Little until someone finishes, and then a faster rise of the share of finished runs |
| `final,goal,places` | Half of the tries begin at places that the population has reached, more often where it fails | The largest gain, because most frames are now spent on the part that it already knows |
| `final,goal,places,stomp` | 100 points for each defeated enemy, each one once | Fewer deaths by enemies, which are the most common end today |

The last one was Matheus's idea. It is also a test of the warning by Ng and others: a reward for something on the way can become the goal. That is why an enemy counts once, and why a hunter who defeats 20 enemies still gets less than somebody who only finishes.

Three seeds are few. They can show a large difference, not a small one, so the results will be shown one by one and not only as a mean.

Later, if these are not enough: lexicase selection with each place as a case of its own, and novelty when the exam does not improve.

After the level is passed comes style: breaking blocks, coins and the mushroom, with the points of the game itself as the score, starting from the champion. The network needs two things for that which it does not have yet: it cannot tell a question block from the ground, and it cannot jump without running to the right.

An idea that does not help is written down and taken out again.

**What came out:** `final` did not help, against what the table expects. [Experiment 004](../experiments/004-five-recipes-again) has the numbers, and the next recipes do without it. Without it, `places` and `stomp` together got about as far as `plain`, and [experiment 005](../experiments/005-four-times-longer) finished the level for the first time, in 6 of 600 runs.

## Why not a library

[Jenetics](https://github.com/jenetics/jenetics) is an active library for genetic algorithms in Java. Our own evolution has fewer than 80 lines, and most of the ideas above are about how to score a noisy game, which a library leaves to its user anyway. It will be compared once the level is passed, with the same time and seeds. For methods with gradients, such as PPO, a library like DJL would be the first choice.
