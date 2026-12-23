# Social recovery wallet

An Ethereum wallet you can get back with the help of a friend, instead of a seed phrase.

**Team:** Owen Thomas Drye, Edoardo Ribon, Anas Bergui, Walid Belgued, Lucas Brodier. Built at BSA The Hackathon on 11 October 2026.

**My part:** the key recovery, with two teammates.

> This is a prototype. It runs on Sepolia, an Ethereum test network, and refuses to start on mainnet. Don't use it with real funds.

## How recovery works

When a wallet is created, its private key is split into three parts with [Shamir's Secret Sharing](https://en.wikipedia.org/wiki/Shamir%27s_secret_sharing). Any two parts rebuild the key. One part alone reveals nothing about it.

| Part | Who keeps it |
|---|---|
| 1 | The owner |
| 2 | A friend chosen by the owner |
| 3 | The server |

If the owner forgets the passkey:

1. The owner enters their part and their friend's part.
2. The app rebuilds the key and derives its address.
3. **It compares this address with the wallet's address.** Shamir's scheme can't detect wrong parts: it returns a wrong key instead of an error. Without this check, a mistake could overwrite a good wallet.
4. If they match, the key is encrypted with a new passkey and replaces the old file in one atomic step.

| Wallet | Recovery refused: these parts belong to another wallet |
|---|---|
| ![Wallet page with the balance, the address and the send button](docs/wallet.png) | ![Recovery form with an error saying that nothing was changed](docs/recovery-refused.png) |

## Run it

You need Java 17 and Maven.

```
mvn spring-boot:run
```

The app opens at http://localhost:8080 and only accepts connections from your computer. Wallets are stored in `data/`, which Git ignores.

```
mvn verify
```

This runs the tests. They cover the key splitting, the recovery and the storage, with real encryption and no network.

## Structure

```
src/main/java/socialwallet/
  recovery/   Key splitting and recovery
  wallet/     Encrypted storage, balance and transfers (web3j)
  views/      Web pages (Vaadin)
```

## Known limits

- **No accounts.** The app is a local demo with one wallet and no login.
- **The key is decrypted on the server.** Vaadin runs on the server side, so the passkey passes through it. A real wallet would do this in the browser or on the phone.
- **The server's part can't be requested yet.** If the owner or the friend loses their part, the third one is there, but releasing it safely needs an identity check that we did not build.
- **Parts can't be revoked.** Recovery changes the passkey, not the key, so old parts still work. If two parts leak, move the funds to a new wallet.

## Changes since the hackathon

- Recovery now refuses the parts of another wallet. The first version deleted the current wallet and reported a success.
- The friend's part is now shown to the owner, who hands it over in person. It was generated but never delivered.
- The placeholder login, the bank logo and the simulated price chart were removed.
- Replaced wallets are archived, and tests were added.
