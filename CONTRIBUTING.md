# Contribution Guidelines

Feel free to work on any open issue, you don't need to ask permission first. This year, the hacktoberfest label will be added to any PR and associated issue during the month of October.

If you discover an issue you would like to work on, you can add a new issue to the list. If it meets our criteria, it will be available to work on (if not, it will be closed after review).

# Who is allowed to submit pull requests for this project?

Anyone can submit pull requests for code, tests, or documentation.

# How do you decide which pull requests to accept?

* Does it call out a bug that needs to be fixed? If so, it goes to the top of the list.
* Does it fix a major user inconvenience? These are given high priority as well.
* Does it align with the specs? If not, it will probably not be accepted. It turns out there are gray areas in the specs. If this is in a gray area, it will likely be given the benefit of the doubt.
* Does it break the existing behavior of the lib? If so, it will not be accepted, unless it fixes an egregious bug. This is happening less frequently now.

# Can I change existing tests?

Don't change existing tests. If a test behaves differently in strict mode, condition it to pass in both modes and leave the non-strict inputs and expectations as they are. See JSONObjectTest.unquotedText() for an example.

# For more guidance, see these links:

[README.md (includes build instructions)](https://github.com/stleary/JSON-java#readme)

[FAQ - all your questions answered](https://github.com/stleary/JSON-java/wiki/FAQ)
