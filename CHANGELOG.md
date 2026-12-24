# Changelog

## [0.1.1](https://github.com/brbrown25/testcontainers-scala-kafka-utils/compare/v0.1.0...v0.1.1) (2026-12-24)


### Features

* **docs:** add a documentation site (mdoc + unidoc, GitHub Pages) ([03184bf](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/03184bf8851895f917bc413308bb75d64c20f9ca))
* **docs:** add a documentation site (mdoc + unidoc, GitHub Pages) ([d93c0ea](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/d93c0eaedefe00f5ae10a312424bf791435a2650))


### Bug Fixes

* build kyo with the same Scala 3 version as core and ce ([d577af1](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/d577af11f5dfec792e2f5bb54e2ddfeb99e28ad8))
* **docs:** run docs.yml on pull requests too, build-only ([828faa4](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/828faa463dae6a2bc479d1e333f63c41e7024139))
* **release:** explicitly disable draft mode for release-please's GitHub Releases ([f4a7c0c](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/f4a7c0c07831809262c87b45c99f855c30d1aa12))
* **release:** explicitly disable draft mode for release-please's GitHub Releases ([7ad6793](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/7ad6793130317223da5ad959e6a9e8c3db26c1b1))


### Dependencies

* **actions:** bump actions/deploy-pages from 4 to 5 ([f552494](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/f552494b6d852d494889888dd20f2094162d7fe3))
* **actions:** bump actions/upload-pages-artifact from 4 to 5 ([015833f](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/015833f87dd5a256fce403359e6034f8d97c5e05))
* upgrade kafka-clients from 3.7.2 to 3.9.2 ([72db4aa](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/72db4aa26a65d51f1315605e550baf8471fe7cbe))

## 0.1.0 (2026-12-16)


### ⚠ BREAKING CHANGES

* **core,ce:** split core into a neutral core + a cats-effect (ce) module ([#59](https://github.com/brbrown25/testcontainers-scala-kafka-utils/issues/59))

### Features

* **AdminOps:** Adding in the admin ops. [#2](https://github.com/brbrown25/testcontainers-scala-kafka-utils/issues/2). ([5d72e99](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/5d72e99240cea882dcf911c048aee3fa58cc4eb7))
* **ci:** automate pinned GitHub Actions version bumps ([612f0f1](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/612f0f16dd7657a91f7bb0dd6317e2d91729480e))
* **ci:** remove sbt-github-actions; hand-write and split workflows ([#48](https://github.com/brbrown25/testcontainers-scala-kafka-utils/issues/48)) ([3301c21](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/3301c21899d5de09162d55b05d6b690020a61c5b))
* **ConsumerOps:** Adding in the consumer ops. [#2](https://github.com/brbrown25/testcontainers-scala-kafka-utils/issues/2). ([3283d46](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/3283d4661b33d4e9dc076fa03ddc50f55e1d0cff))
* **core,ce,zio,kyo:** layer consumer properties consistently; add per-call and admin properties. DE-1806 ([f7b22ef](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/f7b22efd2259db03cfd07c8225162265d6f6e337))
* **core,ce:** split core into a neutral core + a cats-effect (ce) module ([#59](https://github.com/brbrown25/testcontainers-scala-kafka-utils/issues/59)) ([ba9984b](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/ba9984b48c8ad9347b00511b85027d071b36fff9))
* **deps:** build against fs2-kafka 3.5.1. DE-1806 ([c1b185a](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/c1b185a3e4b8eba40cefb8836eab77ba325facfe))
* **kyo:** Kyo module wrapping core ops at cats.effect.IO via kyo-cats ([#35](https://github.com/brbrown25/testcontainers-scala-kafka-utils/issues/35)) ([62df2c5](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/62df2c5b274ee94f6e7d4e9d16ef4333acd152a6))
* **ProducerOps:** Adding in methods for the producer ops. [#2](https://github.com/brbrown25/testcontainers-scala-kafka-utils/issues/2). ([082b196](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/082b196d5e78f21c1220dd1ee4acf9ef8f4c09c6))
* **publish:** add dedicated publish job for kyo; docs(readme): add badges ([6d5c8e1](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/6d5c8e1289b574925bd9d54a8df4ba7d0574c5d5))
* **release:** wire up release-please; fix kyo's publish checkout for real tags ([302ac28](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/302ac28c71a9b62b65d843e4a4297dd026b72bbd))
* **structure:** Adding the initial skeleton structure. [#1](https://github.com/brbrown25/testcontainers-scala-kafka-utils/issues/1). ([2e27dc2](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/2e27dc2110e8167aaaf3aa8c7f4fdda958c428d7))
* **zio:** ZIO module wrapping core's F[_]: Async ops at Task ([#7](https://github.com/brbrown25/testcontainers-scala-kafka-utils/issues/7)) ([4749412](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/4749412920cf075a09fe657cbe0633aad4b34a3d))


### Bug Fixes

* **build:** delete version.sbt, let sbt-dynver compute version from git ([cabce61](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/cabce61dade3df2397b75416365e481b00b803f6))
* **ci:** bump sbt-scoverage, pin its compiler-plugin version for our exact Scala patches ([d321ec4](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/d321ec47db0d72fcd597d535c2bef86ada77fd31))
* **ci:** bump-pinned-actions PR scopes to build.sbt only ([323a094](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/323a094f96f3794cdb4f9211a70deb1191b77a3d))
* **ci:** isolate zio's JDK 17 requirement into its own job ([f1a7fc0](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/f1a7fc0f8d50939a58111736ad15fb531083f3b1))
* **ci:** resolve build/test dependencies through Google's Maven Central mirror. DE-1806 ([54363b9](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/54363b9d2f1e7074e58255d6049f1d8d8c3f90c2))
* **ci:** resolve publish dependencies through Google's Maven Central mirror. DE-1806 ([8445c7a](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/8445c7ababe0edd04251ca77e6094ebd3a70c36c))
* **ci:** use portable sed instead of sd in bump-pinned-actions.sh ([1306909](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/13069095939aa3906ee41249d4a85a71a7ea209b))
* **core:** resolve subscribe/Stream method collision from fs2-core 3.16.0 ([#39](https://github.com/brbrown25/testcontainers-scala-kafka-utils/issues/39)) ([76b27a6](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/76b27a6cb7655652f1ed7ca57a2734bad76e3fc5))
* **Dependencies:** Fixing an issue with running compile. [#10](https://github.com/brbrown25/testcontainers-scala-kafka-utils/issues/10). ([cd8cf7e](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/cd8cf7eab407890d59a2b1a39c0c91cb64dba635))
* **deps:** upgrade to stable munit 1.x, unblocking testcontainers-scala bumps ([9a0290b](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/9a0290b3ab47597d1f86395073060876c8e3eccd))
* **publish:** stop core from cross-publishing at Scala 3.8.4 ([#44](https://github.com/brbrown25/testcontainers-scala-kafka-utils/issues/44)) ([9adf8de](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/9adf8de0706e713727693e8effaef1cca6f3b2a8))
* **release:** migrate publishing to Sonatype's Central Portal ([#34](https://github.com/brbrown25/testcontainers-scala-kafka-utils/issues/34)) ([0676688](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/067668823274611b9ca1d5debc91f2e05817076d))


### Dependencies

* **actions:** bump actions/checkout from 4 to 7 ([6d9d39a](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/6d9d39a7968e2d96a3323649ea369dfcdbc41af3))


### Chores

* release 0.1.0 ([a661613](https://github.com/brbrown25/testcontainers-scala-kafka-utils/commit/a661613a27f7ac7f600181a873d9b338a81a0c4d))
