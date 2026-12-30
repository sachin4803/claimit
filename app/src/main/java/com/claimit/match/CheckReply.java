package com.claimit.match;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads the language model's answer. If any report is missing or unclear, the whole answer is refused. */
public final class CheckReply {

    private static final int MAX_REASON = 300;
    private static final Pattern LINE = Pattern.compile(
            "^\\W*(?:report\\s*)?(\\d+)\\W*\\|\\W*(LIKELY|POSSIBLE|UNLIKELY)\\W*(?:\\|\\s*(.*))?$",
            Pattern.CASE_INSENSITIVE);

    private CheckReply() {
    }

    public static Optional<List<Verdict>> read(String reply, int expected) {
        if (reply == null) {
            return Optional.empty();
        }
        Verdict[] verdicts = new Verdict[expected];
        for (String line : reply.split("\\R")) {
            Matcher matcher = LINE.matcher(line.trim());
            if (!matcher.matches() || matcher.group(1).length() > 3) {
                continue;
            }
            int number = Integer.parseInt(matcher.group(1));
            if (number < 1 || number > expected || verdicts[number - 1] != null) {
                return Optional.empty();
            }
            MatchResult result = MatchResult.valueOf(matcher.group(2).toUpperCase(Locale.ROOT));
            String reason = matcher.group(3) == null ? "" : matcher.group(3).trim();
            verdicts[number - 1] = new Verdict(result,
                    reason.length() > MAX_REASON ? reason.substring(0, MAX_REASON) : reason);
        }
        return Arrays.asList(verdicts).contains(null)
                ? Optional.empty()
                : Optional.of(new ArrayList<>(Arrays.asList(verdicts)));
    }
}
