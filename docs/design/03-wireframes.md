---
title: UI Wireframes
author: Sam
date: 2026-12-15
---

# UI Wireframes

Low-fidelity layouts for the main screens. The final UI uses shadcn/ui components (Card, Table,
Badge, Dialog, Form, Select, Tabs, Sonner toasts), so the component used for each area is named in
brackets.

## 0. Shared layout (all roles after login)

```
+----------------------------------------------------------------------------+
| [logo] Comprehensive Evaluation      2025-2026 Academic Year   Zhang Wei v |
|                                                   (Student)    [Log out]   |
+------------------+---------------------------------------------------------+
| Dashboard        |                                                         |
| My Applications  |                 page content                            |
| New Application  |                                                         |
| My Score         |                                                         |
| Class Ranking    |                                                         |
|                  |                                                         |
| (menu items      |                                                         |
|  depend on role) |                                                         |
+------------------+---------------------------------------------------------+
```

Menu by role:

| Role | Menu |
|---|---|
| Student | Dashboard, My Applications, New Application, My Score, Class Ranking |
| Class Rep | Student menu + Review Queue |
| Advisor | Dashboard, Review Queue, Base Scores, Deductions, Rankings, Statistics, Export |
| Admin | Dashboard, Majors, Classes, Users, Categories & Rules, Periods, Base Scores, Deductions, Rankings, Statistics, Export |

On a phone-sized window the sidebar collapses into a menu button (Sheet).

## 1. Login

```
+--------------------------------------------------+
|                                                  |
|        Comprehensive Evaluation System           |
|     Student evaluation and conduct credit        |
|                                                  |
|   +------------------------------------------+   |
|   | Username  [______________________]       |   |
|   | Password  [______________________]       |   |
|   |                                          |   |
|   | ! Wrong username or password             |   |  <- shown only on error
|   |                                          |   |
|   |            [      Log in      ]          |   |
|   +------------------------------------------+   |
+--------------------------------------------------+
```

After login the user goes to the home page of their role. A wrong password shows an inline error
and keeps the username.

## 2. Student dashboard

```
+-----------------+-----------------+-----------------+-----------------+
| Total score     | Class rank      | Approved bonus  | Pending         |
| 85.00           | 3 / 4           | 3.00 pts        | 1 application   |
+-----------------+-----------------+-----------------+-----------------+
| Score breakdown [Card + ECharts bar]  | Recent activity [Card]          |
|  Base         ######################  |  12-14 Marathon volunteer       |
|  Civic        #                       |        Approved by advisor      |
|  Sports       #                       |  12-13 Programming contest      |
|  Volunteer    ###                     |        Waiting for class rep    |
|  Competition                          |                                 |
|  Deductions   -                       |                                 |
+---------------------------------------+---------------------------------+
```

## 3. My Applications

```
 My Applications                                       [+ New Application]
 Status: [All v]   Category: [All v]   Search: [___________]

+----+------------------------------+-------------+--------+----------------+------------+
| #  | Title                        | Category    | Points | Status [Badge] | Actions    |
+----+------------------------------+-------------+--------+----------------+------------+
| 1  | City marathon volunteer      | Volunteer   | 3 / 3  | Approved       | View       |
| 2  | Provincial programming...    | Competition | 6      | Pending rep    | View       |
| 5  | Robotics club leader         | Sports      | 2      | Draft          | Edit Submit|
| 4  | Returned lost wallet         | Civic       | 3      | Returned       | Edit       |
+----+------------------------------+-------------+--------+----------------+------------+
                                                         < 1 2 >
```

Badge colours: Draft grey, Pending blue, Returned amber, Rejected red, Approved green.

## 4. New / Edit Application

```
 New Application
+--------------------------------------------------------------------+
| Category      [Competition Awards              v]                  |
| Rule          [Provincial competition prize    v]  default 6 pts   |
| Title         [________________________________]                   |
| Description   [________________________________]                   |
|               [________________________________]                   |
| Points        [ 6.00 ]   (max for this category: 20)               |
| Proof files   [ Drop files here or Browse ]  pdf / jpg / png, 5 MB |
|               certificate.pdf  (312 KB)  [x]                       |
|                                                                    |
| Return comment (only when returned):                               |
|   "Please attach the thank-you letter from the owner." - Zhou Min  |
|                                                                    |
|                       [Save draft]   [Submit for review]           |
+--------------------------------------------------------------------+
```

## 5. Application detail (all roles that can see it)

```
 Provincial programming contest                       Status: Pending advisor
+-------------------------------------+------------------------------------+
| Student: Zhang Wei (2024 CS 1)      | Review history [timeline]          |
| Category: Competition Awards        |  o 12-13 10:02 Submitted           |
| Rule: Provincial competition prize  |  o 12-14 09:15 Zhou Min approved   |
| Claimed: 6.00   Final: -            |       "Certificate checked."       |
| Description: ...                    |  o (waiting for advisor)           |
| Proof: [certificate.pdf] [preview]  |                                    |
+-------------------------------------+------------------------------------+
```

## 6. Review Queue (class rep: first tier)

```
 Review Queue - 2024 Computer Science 1            Pending: 2
+----+--------------+-------------------------+-------------+--------+---------+
| #  | Student      | Title                   | Category    | Points |         |
+----+--------------+-------------------------+-------------+--------+---------+
| 2  | Zhang Wei    | Provincial programming  | Competition | 6      | Review  |
+----+--------------+-------------------------+-------------+--------+---------+

 Review dialog [Dialog]
+--------------------------------------------------------+
| Provincial programming contest - Zhang Wei             |
| Proof: certificate.pdf [open]                          |
| Comment [____________________________________]         |
|          (required for Reject and Return)              |
|     [Return for revision]  [Reject]  [Approve]         |
+--------------------------------------------------------+
```

## 7. Review Queue (advisor: second tier, batch)

```
 Review Queue      Class: [All my classes v]       [Confirm selected (2)]
+---+----+--------------+------------------+--------+--------------+-------------+
|[ ]| #  | Student      | Title            | Claim  | Final points | Rep comment |
+---+----+--------------+------------------+--------+--------------+-------------+
|[x]| 3  | Liu Yang     | 400 m silver     | 3.00   | [ 3.00 ]     | Confirms... |
|[x]| 9  | Xu Jing      | Debate final     | 2.00   | [ 2.00 ]     | Checked     |
+---+----+--------------+------------------+--------+--------------+-------------+
 Single item: [Return] [Reject] [Confirm]
```

If one item in a batch fails, the whole batch is rolled back and a toast names the failing item.

## 8. Base Scores (advisor / admin)

```
 Base Scores   Class: [2024 Computer Science 1 v]   Period: [2025-2026 v]
                                                   [Import Excel] [Template]
+--------------+------------+-----------------+------------+
| Student no.  | Name       | Academic score  |            |
+--------------+------------+-----------------+------------+
| rep          | Zhou Min   | [ 86.50 ]       | Saved      |
| student      | Zhang Wei  | [ 82.00 ]       | Saved      |
| stu1004      | Huang Li   | [ 79.00 ]       | Saved      |
+--------------+------------+-----------------+------------+
                                         [Save changes]
```

The period defaults to the active one. The XLSX template fills student numbers as text and leaves scores blank. Leave a score blank to skip it. Import errors identify the worksheet row and prevent any scores from saving. The import dialog includes a checkbox to replace saved scores with different values.

### Deductions

The class and period selectors filter the deduction table. Each record shows student, category, points, reason, actor and time. The **Add deduction** dialog selects a student and an enabled deduction category, then accepts positive decimal points and a reason.

## 9. Rankings (advisor / admin; students see their own class)

```
 Rankings   Period: [2025-2026 v]   Scope: (o) Class ( ) Major   [2024 CS 1 v]
                                         [Recalculate]  [Export Excel]
+------+--------------+-------+--------+-----------+-------+
| Rank | Student      | Base  | Bonus  | Deduction | Total |
+------+--------------+-------+--------+-----------+-------+
| 1    | Liu Yang     | 88.25 | 0.00   | 0.00      | 88.25 |
| 2    | Zhou Min     | 86.50 | 0.00   | 0.00      | 86.50 |
| 3    | Zhang Wei    | 82.00 | 3.00   | 0.00      | 85.00 |
| 4    | Huang Li     | 79.00 | 0.00   | 5.00      | 74.00 |
+------+--------------+-------+--------+-----------+-------+
 Click a row to open the student's itemized breakdown.
```

## 10. Admin: Users

```
 Users   Role: [All v]  Class: [All v]  Search: [______]          [+ Add user]
+----------+----------------+-----------+------------------+---------+-----------------+
| Username | Name           | Role      | Class / Classes  | Status  | Actions         |
+----------+----------------+-----------+------------------+---------+-----------------+
| advisor  | Wang Fang      | Advisor   | CS 1, CS 2       | Enabled | Edit Assign ... |
| rep      | Zhou Min       | Class rep | CS 1             | Enabled | Edit Reset  ... |
+----------+----------------+-----------+------------------+---------+-----------------+
```

## 11. Admin: Categories & Rules

```
+------------------------------------+---------------------------------------------+
| Categories                [+ Add]  | Rules in "Competition Awards"     [+ Add]   |
| Academic Performance  BASE   0.60  | National competition prize      10.00  Edit |
| Civic & Ethical       BONUS  0.10  | Provincial competition prize     6.00  Edit |
| ...                                | School competition prize         3.00  Edit |
| > Competition Awards  BONUS  0.10  |                                             |
|   max 20 pts   [Edit] [Disable]    |                                             |
+------------------------------------+---------------------------------------------+
```

## 12. Error pages

- **403**: "You do not have permission to view this page." with a button back to the home page.
- **404**: "Page not found."
- Expired login: toast "Your session has expired, please log in again" and redirect to Login.
