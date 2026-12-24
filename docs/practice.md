# SkillSwap | Hands-on practice

Use Alt+Tab to switch between Guide, Sara and Omar.
Press Enter in Guide to see each step. B goes back. V shows live MySQL rows.
In the student windows, type ONE answer at a time and press Enter after each.
For example, 2 -> 2 means type 2, press Enter, type 2, press Enter.
[blank] means press Enter without typing. The letter o means yes in French.

This session uses a separate temporary MySQL database and a local chat server.
Keep Guide open. At the end use Q then y in Guide to discard practice data.
To start again from the SkillSwap folder, run

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\practice.ps1

## 1. Sign in and check the starting balances

- Sara window | sara@test.ma -> demo123
- Omar window | omar@test.ma -> demo123
- Passwords may be hidden as you type. Look for Messagerie en direct connectee.
- In each student window, type 1 at Choix to view the profile.
- Sara has 20 SP available and 20 blocked. Omar has 40 available.
- Sara | 15 shows a past lesson awaiting confirmation. Leave it for step 8.
- Sara | 18 lists requests. Exchange 1 is the prepared Python lesson.

## 2. Find a partner and generate a learning plan

- Sara | 2 -> 2
- The first 2 opens Matching. The second selects Python.
- Look for Omar, 100/100 DIRECT. He can teach Python and wants to learn Java.
- Sara | 3 -> Apprendre Python -> DEBUTANT -> 4 -> 3
- That asks for four hours per week for three weeks. Look for LOCAL and the steps.
- Practice disables the external AI key. No paid request is made.

## 3. Track progress and adapt the plan

- Sara | 4 -> 1 -> C -> 1 starts step 1 of plan 1.
- Sara | 4 -> 1 -> T -> 1 completes it. Look for 33 percent.
- Sara | 4 -> 1 -> R shows what remains.
- Sara | 4 -> 1 -> A -> INTERMEDIAIRE -> 5 -> 4 creates an adapted version.
- Sara | 4 -> 2 -> 0 opens the new plan and returns to the menu.
- Sara | 4 -> 1 -> 0 verifies the old plan still has its progress.

## 4. Update the profile and calendar

- Sara | 13 -> 3 -> INTERMEDIAIRE -> MAITRISEE adds JavaScript.
- Repeat that sequence. The duplicate should be rejected.
- Sara | 14 -> [blank] -> 18:00 -> 19:00 adds a free hour tomorrow.
- Sara | 1 shows the new skill and the extra hour.
- Both students already have tomorrow from 09:00 to 17:00 available.

## 5. Test live chat and offline history

- Sara | 9 -> 2 -> Bonjour Omar
- Watch Omar's window. A private message should appear without refreshing.
- Omar | 9 -> 1 -> Salut Sara
- Sara | 10 shows the conversation.
- Omar | 0 logs out. Stop at the email prompt.
- Sara | 9 -> 2 -> A demain
- Omar | omar@test.ma -> demo123 -> 10 should show A demain as well.

## 6. Book a direct exchange without spending points

- Sara | 5 -> 2 -> 2 -> DIRECT -> 1 offers Java in return for Python.
- Omar | 18 lists requests. Check that the new exchange is number 2.
- Omar | 6 -> 2 -> o accepts it. Use the letter o.
- Sara | 7 -> 2 -> [blank] -> 09:00 -> 60
- Sara | 15 shows two lessons tomorrow, one in each direction from 09:00 to 11:00.
- Sara | 8 -> 2 -> 1 should say Seance pas encore finie. This is expected.
- Guide | V shows unchanged balances. Use the IDs shown by 18 if yours differ.

## 7. Test a booking conflict, blocked points and a refund

- Sara | 5 -> 2 -> 2 -> INDIRECT creates exchange 3.
- Omar | 6 -> 3 -> o accepts it.
- Sara | 7 -> 3 -> [blank] -> 09:30 -> 30
- Expect Creneau indisponible because the direct exchange occupies that time.
- Sara | 7 -> 3 -> [blank] -> 11:00 -> 30 succeeds.
- Sara | 1 shows 10 available and 30 blocked. Guide | V shows the same values.
- Sara | 16 -> 3 -> o cancels the reservation. Then 12 shows REMBOURSEMENT.
- Sara | 1 should again show 20 available and 20 blocked.

## 8. Pay for the past lesson with two confirmations

- Use exchange 1, lesson 1. This prepared lesson ended yesterday.
- Sara | 8 -> 1 -> 1 confirms her side. Omar has not been paid yet.
- Guide | V still shows 20 blocked for Sara and 40 available for Omar.
- Omar | 8 -> 1 -> 1 finishes the lesson. Expect Seance terminee.
- In each student window use 1, then 12. Look for TRANSFERT.
- Sara has 20 available, Omar has 60, and neither has blocked points.
- Omar | 8 -> 1 -> 1 again must fail. Guide | V verifies no second payment.

## 9. Leave a review and check the rating

- Sara | 11 -> 1 -> 1 -> 5 -> Merci
- Look for Evaluation enregistree. The first two 1s identify exchange and lesson.
- Omar | 1 should show a 5.0/5 rating.
- Repeat Sara's review. A second review by the same student should be rejected.
- Omar | 1 should still show one review.

## 10. Verify that MySQL remembers your work

- Sara | 0 logs out. At Email, type 0 again to close that client.
- Guide | S opens a new Sara window in the same practice session.
- Sara | sara@test.ma -> demo123
- Sara | 4 -> 1 -> 0 shows the original plan with its progress.
- Sara | 10 shows messages, 12 shows transactions and 15 shows lessons.
- Guide | V reads the practice database directly. Your normal Workbench
  connection points to a different database and will not show practice changes.

## 11. Register a student and change their name

- Omar | 0 returns to Email. Type the letter I to register.
- Enter Lina, then lina@example.org, then a practice-only password of 8+ characters.
- After Inscription reussie, sign in using that email and password.
- Type 1 and check that Lina starts with 40 SP.
- Type 17 -> Lina Test, then 1 to see the changed name.
- Type 0 to log out. Leave this window at Email for the admin test.

## 12. Create a practice admin and inspect the reports

- Guide | A starts the local admin setup. Create only one administrator.
- Enter Coach, then coach@example.org, then a practice-only password of 12+ characters.
- Wait for Administrateur cree. Switch to the Omar window at Email.
- Sign in with coach@example.org and the password you just chose.
- Look for ADMINISTRATION. Choose 7 to review general statistics.
- Choose 3 for exchanges, 4 for sessions, 5 for transactions and 6 for reviews.
- Find the paid lesson, the refunded booking and Sara's review.

## 13. Test account controls and edit the catalog

- Admin | 1 -> Lina -> [Lina's displayed ID] -> D disables Lina's account.
- Sara window | 0 to log out, then try Lina's email and password. Access should fail.
- Admin | 1 -> Lina -> [same ID] -> A enables the account again.
- Sara window | Sign in as Lina again. This time her profile should open with 1.
- Admin | 2 -> 0 -> Kotlin -> Programmation adds a skill.
- Admin | 2 -> [Kotlin's displayed ID] -> Kotlin -> Dev edits its category.
- Admin | 2 -> [blank] lists the updated catalog and returns to the menu.

## 14. Finish and rerun

- In each client, enter 0 at Choix, then 0 at Email to exit.
- In Guide, enter Q and then y to stop chat and discard only this temporary database.
- To repeat the session, use the first command below from the SkillSwap folder.
- The second runs automatic tests. The third opens the regular project with saved data.

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\practice.ps1
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\run.ps1 Test
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\run.ps1 MySQL
