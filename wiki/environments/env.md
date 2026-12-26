# Environment Variables

MCParty itself reads no environment variables. A build reads two, because the MCLibs libraries come from GitHub Packages, which asks for
a login even for public packages.

| Variable | Meaning |
| --- | --- |
| `GITHUB_ACTOR` | Name of a GitHub account. |
| `GITHUB_TOKEN` | A token of this account with `read:packages`, or `write:packages` to publish the libraries. |

The tests of the storage can also use real databases. Without these variables they use SQLite only.

| Variable | Meaning |
| --- | --- |
| `MCPARTY_TEST_MYSQL`, `MCPARTY_TEST_MARIADB`, `MCPARTY_TEST_POSTGRES` | An empty test database as `db://user:password@host:port/database`. |
| `MCPARTY_TEST_MONGO` | A MongoDB connection string. The tests use the database `mcparty_test`. |
| `MCPARTY_TEST_CENTRAL` | A central server as `http://key@host:port`. |
