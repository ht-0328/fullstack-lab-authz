# fullstack-lab-authz

学習用のタスク管理アプリ [fullstack-lab](https://github.com/ht-0328/fullstack-lab) の中で、利用者の操作を許可するかどうかを判定する API（認可 API）です。

- 機能: 「誰が、どの操作を、何に対して行うか」を受け取り、許可か拒否かを返す
- 言語とフレームワーク: Kotlin、Spring Boot
- 呼び出し元: fullstack-lab では、BFF（画面専用のサーバー側 API。[fullstack-lab-web](https://github.com/ht-0328/fullstack-lab-web) にある）が呼ぶ。BFF は、操作を実行する前に、この API に問い合わせる
- DB: なし。判定の規則は、設定ファイルとコードに書く
- 認証: 行わない。この API は、呼び出し元を確かめない。利用者の ID とロールは、呼ぶ側が渡した値をそのまま使う。fullstack-lab では、BFF がログイン済みの利用者の情報を渡す
- 外部公開: fullstack-lab ではしない。入口の Nginx は、この API へリクエストを転送しない
- サブモジュール: fullstack-lab の `authz/`

```
ブラウザ ─▶ Nginx ─▶ BFF ─┬─▶ 認可 API（このリポジトリ）
                          └─▶ API（認可 API が許可したときだけ呼ぶ）
```

全体の構成と起動の手順は、[fullstack-lab の README](https://github.com/ht-0328/fullstack-lab#readme) にあります。

## エンドポイント

リクエストとレスポンスの項目は、[openapi/authz.yaml](openapi/authz.yaml) にあります。

| 機能 | メソッドとパス | 説明 |
|---|---|---|
| 認可の判定 | `POST /authz/v1/decisions` | 主体、操作、対象を受け取り、許可するかどうかと、その理由を返す。拒否のときも、ステータスコードは 200 で返す |

リクエストで受け取る項目は、次の 3 つです。

| 項目 | 説明 | 例 |
|---|---|---|
| `subject`（主体） | 操作をする利用者。ID、種別（一般利用者か社員か）、ロール | 種別 `STAFF`、ロール `task-admin` |
| `action`（操作） | 行う操作。「対象:操作」の形で書く | `task:read` |
| `resource`（対象） | 操作の対象。種類と、所有者の ID | 種類 `task` |

## 判定の規則

- **社員**: 持っているロールに、その操作が許可されていれば、許可します。対象の所有者は見ません。
- **一般利用者**: 一般利用者に許可された操作で、対象の所有者が自分なら、許可します。タスクの登録だけは、所有者を見ずに許可します。
- **それ以外**: 拒否します。
- **設定**: ロールごとに許可する操作は、[application.yml](src/main/resources/application.yml) に書きます。
- **実装**: [Policy.kt](src/main/kotlin/com/example/fullstacklab/authz/Policy.kt) にあります。

## フォルダ構成

```
authz/
├── openapi/authz.yaml                    # OpenAPI の仕様
├── src/main/kotlin/                      # API の実装（手で書くコード）
├── src/main/resources/application.yml    # ロールごとに許可する操作の設定
├── src/generated/                        # 仕様から生成したコード（手で直さない）
├── src/test/                             # 単体テスト
├── client/                               # この API を呼ぶためのライブラリ authz-client
├── karate/                               # API テスト
├── compose.test.yaml                     # API テスト用の Compose の定義
├── Dockerfile                            # API のイメージ。単体テストもここで動かす
└── build.gradle.kts、gradle.properties   # ビルドの設定と、API のバージョン
```

## OpenAPI の仕様と生成コード

- [openapi/authz.yaml](openapi/authz.yaml) は、リクエストとレスポンスの形式を書いた OpenAPI の仕様です。
- fullstack-lab では、この仕様を「契約」とも呼びます。
- 仕様から、次の 2 つのコードを生成します。

| 生成物 | 出力先 | 説明 |
|---|---|---|
| サーバー側のコード | `src/generated` | リクエストを受け取るクラスのインターフェースと、リクエストとレスポンスのクラス。[DecisionController](src/main/kotlin/com/example/fullstacklab/authz/DecisionController.kt) が、このインターフェースを実装する |
| `authz-client` | `client/src/generated` | この API を呼ぶためのライブラリ（API クライアント） |

- 生成したコードは git に入れます。手では直しません。
- 生成し忘れと手での修正は、`docker build --target test .` が見つけます（[Dockerfile](Dockerfile) の `check-generated` ステージ）。

## API クライアント `authz-client`

- この API を呼ぶときは、`authz-client` を使います。HTTP のリクエストを自分で組み立てずに、関数の呼び出しで API を呼べます。
- `authz-client` は Kotlin のライブラリで、仕様から生成します。
- 呼び出しに使うクラスは [DecisionsApi](client/src/generated/kotlin/com/example/fullstacklab/authzclient/apis/DecisionsApi.kt) です。
- fullstack-lab では、BFF が使っています。

### 依存の追加

呼ぶ側の `build.gradle.kts` に、次の 1 行を足します。

```kotlin
implementation("com.example.fullstacklab:authz-client:<バージョン>")
```

- バージョンは、この API のバージョンと同じです（[gradle.properties](gradle.properties) の `version`）。
- 取得元は、`authz-client` を publish した Maven リポジトリです。

### publish

- publish は、`authz-client` を Maven リポジトリ（Java と Kotlin のライブラリの置き場）に登録することです。呼ぶ側は、そこから取得します。
- publish 済みのバージョンは上書きしません。API を変えたら、バージョンを上げます。
- main にマージすると、CI が GitHub Packages（GitHub が提供するライブラリの置き場）へ publish します。テストが通ったときだけです。同じバージョンが publish 済みなら、何もしません。

手元で publish するコマンドは、次のとおりです。

```bash
./gradlew :client:publish
```

- ホストに JDK が無いときは、fullstack-lab の `./scripts/publish-clients.sh` を使います。
- publish 先は、次の環境変数で決まります。

| 環境変数 | 説明 | 既定値 |
|---|---|---|
| `MAVEN_REPO_PUBLISH_URL` | publish 先の Maven リポジトリの URL | `http://localhost:8081/releases`（fullstack-lab がローカルで起動する Maven リポジトリ Reposilite） |
| `MAVEN_REPO_USER`、`MAVEN_REPO_PASSWORD` | publish 先の資格情報 | 空 |

## API の変更手順

1. [openapi/authz.yaml](openapi/authz.yaml) を直します。
2. バージョンを上げます。次の 2 か所を同じ値にします。値が違うと publish が失敗します。
   - [openapi/authz.yaml](openapi/authz.yaml) の `info.version`
   - [gradle.properties](gradle.properties) の `version`
3. `./gradlew generate` でコードを生成し直します。ホストに JDK が無いときは、fullstack-lab の `./scripts/generate.sh` を使います。
4. 実装とテストを直します。
5. 生成したコードも同じコミットに含めて、PR を出します。
6. PR を main にマージします。CI が、新しいバージョンの `authz-client` を publish します。
7. この API を呼ぶ側で、`authz-client` のバージョンを上げます。fullstack-lab では、`web` リポジトリの `bff/gradle.properties` にある `authzClientVersion` です。

## テスト

テストは 2 種類です。どちらも Docker の中で動きます。ホストに JDK は要りません。

| 種類 | コマンド | 確認内容 |
|---|---|---|
| 単体テスト | `docker build --target test .` | 生成したコードが仕様と一致すること。判定の規則（[PolicyTest](src/test/kotlin/com/example/fullstacklab/authz/PolicyTest.kt)） |
| API テスト | `docker compose -f compose.test.yaml build && docker compose -f compose.test.yaml run --rm karate` | 起動した API が、仕様どおりのレスポンスを返すこと（[decisions.feature](karate/features/decisions.feature)） |

- **API テストのツール**: Karate（HTTP の API をテストするツール）です。
- **API テストの構成**: [compose.test.yaml](compose.test.yaml) が、この API だけを起動します。他のリポジトリは要りません。
- **API テストの停止と削除**: `docker compose -f compose.test.yaml down -v`
- **全体構成での実行**: fullstack-lab の `./scripts/api-test.sh` を使います。
- **CI**: PR と main への push で、この 2 種類を実行します（[.github/workflows/ci.yml](.github/workflows/ci.yml)）。

## 設計の文書

- 判定の順序、操作ごとの権限、操作とロールの足し方: fullstack-lab の [docs/design/authz/](https://github.com/ht-0328/fullstack-lab/blob/main/docs/design/authz/README.md)
