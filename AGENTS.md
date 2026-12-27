# Al-Adhkar repository instructions

- Preserve Arabic supplication text, source attribution, references, and stable `category:chapter:supplication` identifiers. Preserve offline reading and local user data across upgrades.
- Before development, read this file, [CONTRIBUTING.md](CONTRIBUTING.md), the applicable GitHub templates, and [the release guide](docs/releases.md). Check the branch, worktree, issue, milestone, Project fields, and related PR.
- Assign each issue to a milestone and add it to [Al-Adhkar GitHub Project #8](https://github.com/users/furkancemalcaliskan/projects/8). Fill Status, Priority, Area, Type, Size, and Release Gate. Keep them current and use the Project's Milestone field to track releases.
- Use an English `<type>(<scope>): <imperative description>` issue title, a short scope paragraph, and an `## Acceptance criteria` checklist. Branch from `develop` as `<type>/<issue>-<description>`. Use `#<issue> <type>(<scope>): <description>` commits, conventional PR titles, and `Closes #<issue>` links.
- Squash-merge topic PRs into `develop`. Promote `develop` to `main` through a merge-commit PR. Tag the promoted commit with a signed annotated `vMAJOR.MINOR.PATCH` tag.
- Run relevant builds and host tests. The maintainer performs all emulator and device acceptance. Record the maintainer's result or waiver before considering a release ready. Record only checks that ran.
- Preserve unrelated changes, upstream credits, and GPL-3.0 notices. Confirm authorization before publication. Keep signing material out of Git. Edit README only when requested.
