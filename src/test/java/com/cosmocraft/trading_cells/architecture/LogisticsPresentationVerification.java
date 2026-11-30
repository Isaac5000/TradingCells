package com.cosmocraft.trading_cells.architecture;

import com.cosmocraft.trading_cells.feature.logistics.domain.model.*;
import java.util.List;

final class LogisticsPresentationVerification {
    private LogisticsPresentationVerification() { }

    static void verify() {
        verifyWorkBudget();
        verifyExtractionSchedule();
        verifyFilterEvaluation();
        equal(NetworkAmounts.saturatedAdd(40, 2), 42L);
        equal(NetworkAmounts.saturatedAdd(Long.MAX_VALUE - 1, 1), Long.MAX_VALUE);
        equal(NetworkAmounts.saturatedAdd(Long.MAX_VALUE - 1, 2), Long.MAX_VALUE);
        equal(NetworkAmounts.saturatedAdd(10, -1), 10L);
        equal(NetworkAmountFormat.compact(999, "es_es"), "999");
        equal(NetworkAmountFormat.compact(999_000, "es_es"), "999k");
        equal(NetworkAmountFormat.compact(305_000_000, "es_es"), "305M");
        equal(NetworkAmountFormat.compact(1_000_000_000, "es_es"), "1000M");
        equal(NetworkAmountFormat.compact(999_999_999_999L, "es_es"), "999999M");
        equal(NetworkAmountFormat.compact(1_000_000_000_000L, "es_es"), "1B");
        equal(NetworkAmountFormat.compact(1_000_000_000, "en_us"), "1B");
        equal(NetworkAmountFormat.compact(1_000_000_000_000L, "en_us"), "1T");
        equal(NetworkAmountFormat.compact(Long.MAX_VALUE, "es_es"), "9T");
        equal(NetworkAmountFormat.compact(Long.MAX_VALUE, "en_us"), "9Qi");
        for (int width : List.of(1, 17, 18, 24, 30, 42, 120)) {
            float scale = NetworkAmountFormat.scaleToFit(width, 18);
            if (scale <= 0 || scale > 1 || width * scale > 18.001F) { throw new AssertionError("Count exceeds cell width"); }
        }
        equal(NetworkAmountFormat.scaleToFit(18, 18), 1.0F);
        var rule = new PipeFilterRule(PipeFilterRule.Action.ALLOW, PipeFilterRule.MatchKind.ID,
                "minecraft:diamond", PipeFilterRule.ComponentMatch.IGNORE, "", "lel");
        var draft = new PipeResourceProfile(false, "lem", List.of(rule), PipeResourceProfile.FilterMode.OFF);
        equal(PipeChannelChoices.merge("LE", List.of("le", "len"), draft), List.of("le", "lel", "lem", "len"));
        equal(PipeChannelChoices.merge("lel", List.of("le", "len"), draft), List.of("lel"));
        var many = java.util.stream.IntStream.range(0, 100).mapToObj(index -> "le" + String.format(java.util.Locale.ROOT, "%02d", index)).toList();
        if (PipeChannelChoices.merge("le", many, draft).size() != 16) { throw new AssertionError("Completion window is unbounded"); }
        if (!draft.allows(candidate -> true) || draft.filters().isEmpty()) { throw new AssertionError("Off must preserve rules while bypassing them"); }
        if (new PipeResourceProfile(true, "", List.of(), PipeResourceProfile.FilterMode.WHITELIST).allows(candidate -> false)) {
            throw new AssertionError("An empty whitelist is not equivalent to disabled filtering");
        }
    }

    private static void verifyFilterEvaluation() {
        var target = new PipeRuleTarget("minecraft:overworld", 10, 64, -20);
        var allow = new PipeFilterRule(PipeFilterRule.Action.ALLOW, PipeFilterRule.MatchKind.ID,
                "minecraft:diamond", PipeFilterRule.ComponentMatch.IGNORE, "", "main/first", false, target);
        var deny = new PipeFilterRule(PipeFilterRule.Action.DENY, PipeFilterRule.MatchKind.ID,
                "minecraft:diamond", PipeFilterRule.ComponentMatch.IGNORE, "", "main/second");
        var invertedAllow = new PipeFilterRule(PipeFilterRule.Action.ALLOW, PipeFilterRule.MatchKind.ID,
                "minecraft:diamond", PipeFilterRule.ComponentMatch.IGNORE, "", "main/inverted", true, target);
        var invertedDeny = new PipeFilterRule(PipeFilterRule.Action.DENY, PipeFilterRule.MatchKind.ID,
                "minecraft:diamond", PipeFilterRule.ComponentMatch.IGNORE, "", "", true, null);
        var modes = new PipeResourceProfile.FilterMode[] {
                PipeResourceProfile.FilterMode.RULES, PipeResourceProfile.FilterMode.OFF,
                PipeResourceProfile.FilterMode.WHITELIST, PipeResourceProfile.FilterMode.BLACKLIST
        };
        // Rows follow RULES, OFF, WHITELIST, BLACKLIST; columns follow the four rules above.
        boolean[][] expected = {
                {true, false, false, true},
                {true, true, true, true},
                {true, true, false, false},
                {false, false, true, true}
        };
        var rules = List.of(allow, deny, invertedAllow, invertedDeny);
        for (int row = 0; row < modes.length; row++) {
            for (int column = 0; column < rules.size(); column++) {
                var rule = rules.get(column);
                var profile = new PipeResourceProfile(true, "main", List.of(rule), modes[row]);
                var decision = profile.evaluateFilter(candidate -> true);
                equal(decision.allowed(), expected[row][column]);
                equal(profile.allows(candidate -> true), expected[row][column]);
                boolean off = modes[row] == PipeResourceProfile.FilterMode.OFF;
                equal(decision.routeChannel(), off ? "" : rule.routeChannel());
                equal(java.util.Objects.equals(decision.target(), off ? null : rule.target()), true);
            }
            var profile = new PipeResourceProfile(true, "main", rules, modes[row]);
            var unmatched = profile.evaluateFilter(candidate -> false);
            equal(unmatched.allowed(), modes[row] != PipeResourceProfile.FilterMode.WHITELIST);
            equal(unmatched.routeChannel(), "");
            equal(unmatched.target() == null, true);
        }
        var ordered = new PipeResourceProfile(true, "main", List.of(allow, deny),
                PipeResourceProfile.FilterMode.RULES);
        var first = ordered.evaluateFilter(candidate -> {
            if (candidate == deny) {
                throw new AssertionError("Evaluation must stop at the first match");
            }
            return true;
        });
        equal(first.allowed(), true);
        equal(first.routeChannel(), "main/first");
        equal(first.target(), target);
        var second = ordered.evaluateFilter(candidate -> candidate == deny);
        equal(second.allowed(), false);
        equal(second.routeChannel(), "main/second");
        var disabled = new PipeResourceProfile(false, "main", rules, PipeResourceProfile.FilterMode.OFF);
        var bypass = disabled.evaluateFilter(candidate -> {
            throw new AssertionError("OFF must not inspect resource identity");
        });
        equal(bypass.allowed(), true);
        equal(bypass.routeChannel(), "");
        equal(bypass.target() == null, true);
    }

    private static void verifyExtractionSchedule() {
        var schedule = new ExtractionSchedule<String>();
        equal(schedule.size(), 0);
        equal(schedule.pollDue(0) == null, true);

        schedule.schedule("later", 25);
        schedule.schedule("first", 10);
        schedule.schedule("second", 10);
        schedule.schedule("cancel/item", 10);
        schedule.schedule("cancel/energy", 50);
        schedule.removeMatching(key -> key.startsWith("cancel/"));
        equal(schedule.size(), 3);
        equal(schedule.pollDue(9) == null, true);
        equal(schedule.size(), 3);

        equal(schedule.pollDue(10), "first");
        schedule.schedule("first", 11);
        equal(schedule.pollDue(10), "second");
        equal(schedule.pollDue(10) == null, true);
        equal(schedule.pollDue(11), "first");
        equal(schedule.pollDue(24) == null, true);
        equal(schedule.pollDue(25), "later");
        equal(schedule.size(), 0);

        // A postponed extraction joins the tail of its new due tick.
        schedule.schedule("A", 100);
        schedule.schedule("B", 101);
        equal(schedule.pollDue(100), "A");
        schedule.schedule("A", 101);
        equal(schedule.pollDue(101), "B");
        equal(schedule.pollDue(101), "A");
        equal(schedule.pollDue(101) == null, true);
    }

    private static void verifyWorkBudget() {
        var budget = new NetworkWorkBudget();
        budget.beginTick(100, 3, 5, 2);
        budget.limitFace(1);
        equal(budget.takeOperation(), true);
        equal(budget.takeOperation(), false);
        equal(budget.hasWorldOperations(), true);
        budget.clearFaceLimit();
        equal(budget.takeOperation(), true);
        budget.consumeTopology(3);
        equal(budget.topologyRemaining(), 2);
        equal(budget.takeTerminalEndpoint(), true);
        budget.beginTick(100, 99, 99, 99);
        equal(budget.topologyRemaining(), 2);
        equal(budget.takeOperation(), true);
        equal(budget.takeOperation(), false);
        equal(budget.takeTerminalEndpoint(), true);
        equal(budget.takeTerminalEndpoint(), false);
        budget.beginTick(101, 2, 4, 1);
        equal(budget.takeOperation(), true);
        equal(budget.topologyRemaining(), 4);
        equal(budget.takeTerminalEndpoint(), true);
        equal(budget.takeTerminalEndpoint(), false);
    }

    private static void equal(Object actual, Object expected) {
        if (!expected.equals(actual)) { throw new AssertionError("Expected " + expected + ", got " + actual); }
    }
}
