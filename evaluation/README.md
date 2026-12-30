# Which method finds lost items best?

This compares keyword search, matching by meaning, and RAG on the same reports. It uses the same matching code as
the website, so the numbers describe the real system.

## 1. Collect the descriptions

You need about 60 pairs, plus about 40 found items that nobody lost.

1. Collect about 60 everyday items or photos of them.
2. Show each item to one person, the **finder**, who describes it while looking at it.
3. Ask a different person, the **owner**, to look at it briefly and describe it later from memory.
4. Do not let them see each other's words, and do not correct their spelling. Real reports have mistakes too.
5. For the 40 extra found items, include look-alikes, such as the same kind of bag in another colour.

Enter them in `data/lost-volunteers.csv` and `data/found-volunteers.csv`. Copy the style of the `example` files.

| Column | What to enter |
|---|---|
| `item_id` | The same id in both files for one pair, such as `P01`. Extra found items get ids such as `X01`. |
| `split` | `adjust` for 20 pairs, `test` for the other 40, `decoy` for the extra found items. Choose at random, before you see any results. |
| `category`, `colour` | As on the website, such as `Bag or pouch` and `Blue`. Leave the colour empty if not sure. |
| `brand`, `name` | Leave empty if there is none. |
| `description` | The person's own words, inside double quotes. |

## 2. Run it

Start MySQL and Ollama (see the main README). Keyword search uses MySQL, so the `demo` profile will not work here.

1. In the run configuration, set **Active profiles** to `evaluate`. Keep `CLAIMIT_DB_PASSWORD`.
2. Run it once as it is, to try the small made-up set.
3. Add the environment variable `CLAIMIT_EVALUATION_DATA=volunteers` and run it again.

It stops by itself. The results are in `evaluation/results`:

- `summary-….md`: the table for your report, and the cut-off to put in `application.properties`.
- `ranks-….csv`: where each method placed the correct item.
- `reasons-….csv`: what the AI wrote. Read these by hand and fill in the last column.

## Keep it fair

- Change the prompt, the scores or the cut-off only by looking at the `adjust` pairs.
- After that, run the `test` pairs once and report what you get, even if RAG is no better.
- The `example` files are made up. Never use their numbers in the report.
