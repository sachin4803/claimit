# How ClaimIt works

## The code

| Package in `app` | Job |
|---|---|
| `web` | Connects web addresses to pages |
| `user` | Who the users are, and login |
| `account` | Email links, password reset, the login limit, deleting an account |
| `report` | Lost and found reports |
| `photo` | Shrinks photos and removes hidden location data |
| `match` | The three steps of matching |
| `claim` | From "this could be mine" to "it is back" |
| `place` | Safe places near a pin |
| `lifecycle` | Reminders, closing old reports, deleting private details |
| `mail` | Emails |
| `evaluation` | The comparison for the project report |

The tables are in `app/src/main/resources/schema.sql` and in `diagrams/database.png`.

## Matching

It runs in the background when a report is added, whichever side comes first.

1. **Filter** (`MatchFilter`): the item must be found on or after the day it was lost, with one day of doubt, and inside the owner's search distance.
2. **Retrieve** (`Similarity`, `ItemMatcher`): the descriptions are compared by meaning. The same name, colour or brand adds a little. The five closest are kept.
3. **Check** (`CheckPrompt`, `CheckReply`): the language model reads the five reports and marks each one as likely, possible or unlikely, with a reason. If its answer is missing or unclear, similarity and the cut-off are used instead.

Only the finder ever sees the reason, because it can contain hidden details.

## A claim

| Step | Who | What becomes visible |
|---|---|---|
| Claim | Owner answers the finder's question | The finder sees the answers and the owner's description |
| Accept | Finder | The owner sees the photo |
| Confirm | Owner | The owner sees where the item is, or both see each other's contact details |
| Returned | Both | The case is closed |

- The rules for each step are in `Claim`. What each person may see is decided in one place, `ClaimView`.
- If either person reports a problem, the claim goes on hold. Only the person who reported it can continue.
- An account reported by three different people is paused, and that person is logged out.

## Waiting times

These are in `WaitingRules`, so they are easy to change.

| Report | What happens |
|---|---|
| Lost | After 60 days the owner is asked whether to keep looking. No answer for 7 days closes it. |
| Found | After 30 days the finder is asked to hand the item to the police. After 90 days it closes. |
| A claim nobody moves on | After 7 days both people, or the finder, get a reminder. After 30 days it ends and the reports open again. If one of them already said that the item is back, it counts as returned. |
| Closed or returned | After 30 days the photo and private details are deleted. Until then, a closed report can be opened again. |

## Accounts

- **Login limit** (`LoginGuard`): five wrong passwords for one account, or 30 from one address, mean a wait of 15 minutes.
- **Email links** (`EmailLinkService`): each link works once. The database keeps only a fingerprint of its secret.
- **Session check** (`SessionCheck`): a person is logged out if their account is paused or deleted, or their password changes.
- **Deleting an account** (`AccountService`): the name, email, number, photos and descriptions are removed at once. An empty row stays, because other people's claims are linked to it.

## Where the code differs from the synopsis

- For post, the two people share contact details and arrange the address themselves. The website never stores an address.
- The table for email links is not in the synopsis diagram. `diagrams/database.png` is the current one.
