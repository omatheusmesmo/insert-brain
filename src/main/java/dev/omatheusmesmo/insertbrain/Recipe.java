package dev.omatheusmesmo.insertbrain;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;

/** The ideas that a training uses, so that experiments can compare them with the same code. */
record Recipe(Set<Idea> ideas) {

    /** @param names the ideas, separated by commas, or "plain" for none */
    static Recipe parse(String names) {
        Set<Idea> ideas = EnumSet.noneOf(Idea.class);
        if (!names.equals("plain")) {
            Arrays.stream(names.split(",")).map(name -> Idea.valueOf(name.toUpperCase())).forEach(ideas::add);
        }
        return new Recipe(ideas);
    }

    boolean uses(Idea idea) {
        return ideas.contains(idea);
    }

    enum Idea {
        /** The best networks play more tries before they become parents. */
        FINAL,
        /** The score pays for finishing far more than for distance, and time only costs in finished tries. */
        GOAL,
        /** Half of the tries begin at places that the networks have reached, more often where they fail. */
        PLACES,
        /** Each enemy that Mario defeats is worth some points, once. */
        STOMP
    }
}
