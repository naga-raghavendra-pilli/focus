# Security

## Report a problem

Please don't open a public issue. On this repository's **Security** tab, choose **Report a vulnerability**. Only the maintainer can see the report. Only the newest release gets fixes.

## What Focus can and cannot do

- It has no internet permission, so it cannot send data anywhere. Each build fails if the list of permissions changes.
- It keeps your settings, study sessions and timed passes in its private storage. They are left out of cloud backups and transfers to a new phone.
- It asks Android which app is in front, and forgets the name of any app that is not on your block list. It never reads screen content.
- Other apps can open Focus, but cannot start or stop its blocking service.

Focus is a self-control tool, not a lock. Anyone who can unlock your phone can turn it off, withdraw its permissions or uninstall it. It cannot protect a phone that is rooted or already has malware.

## Check a download

Every release from v0.5 on is signed and has a record of the commit it was built from. With the [GitHub CLI](https://cli.github.com):

```
gh attestation verify Focus.apk --repo naga-raghavendra-pilli/focus
```

The signing certificate's SHA-256 is `1281bfba1ed19bec33407a76e7bbefa5923bcc78aef777af5503d68d81cbb6c4`.
