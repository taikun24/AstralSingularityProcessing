**日本語** | [English](README.en.md)

# Astral Singularity Processing

同じアイテム 2,147,483,647 個を 1 個の「圧縮シンギュラリティ」にまとめ、まとめたまま Mekanism の機械で加工する Minecraft 1.20.1 (Forge) の Mod です。

![地面に落とした圧縮シンギュラリティと、シンギュラリティ圧縮機・展開機](.github/images/world.png)

## 必要環境

| | バージョン |
|---|---|
| Minecraft / Forge | 1.20.1 / 47 以上 |
| [Mekanism](https://www.curseforge.com/minecraft/mc-mods/mekanism) (必須) | 10.4.16 以上 |
| [Applied Energistics 2](https://www.curseforge.com/minecraft/mc-mods/applied-energistics-2) (任意。MEシンギュラリティセル用) | 15.4 以上 |
| [Astral Mekanism & Energistics](https://www.curseforge.com/minecraft/mc-mods/astral-mekanism) (任意) | 1.8.2 以上を推奨 |
| [InsaneAE](https://www.curseforge.com/minecraft/mc-mods/insaneae) (任意) | 1.1.6 以上 |

## 追加されるもの

### 圧縮シンギュラリティ

アイテム 2,147,483,647 個が 1 個になります。圧縮シンギュラリティを 2,147,483,647 個まとめると圧縮段階が 1 つ上がり、2,147,483,647 段階まで圧縮できます。

NBT や耐久値を持つアイテムと、スタックできないアイテムは圧縮できません。タグ `astral_singularity:uncompressible` に入れたアイテムも対象外になります。

### シンギュラリティ圧縮機・シンギュラリティ展開機

![シンギュラリティ展開機の画面](.github/images/expander.png)

圧縮機はアイテムを目標の圧縮段階までまとめ、展開機は低い圧縮段階や元のアイテムに戻します。圧縮段階は画面で直接入力できます。どちらもエネルギーは使いません。

隣の Mekanism の機械や ME インターフェースとは、1 スタックを超える個数を一度に受け渡しします。

### シンギュラリティ処理アップグレード

Mekanism の機械に 1 個入れると、圧縮シンギュラリティをまとめたまま加工できます。個数の比率は元のレシピと同じです。たとえば鉄の原石の圧縮シンギュラリティ 3 個は、鉄の粉の圧縮シンギュラリティ 4 個になります。

- 粉砕機、濃縮室、エネルギー炉、精密製材機、結合機と、それぞれの工場で使えます。
- 化学物質を使う機械は、タンクに 2,147,483,647 mB 以上入るもの (Astral Mekanism & Energistics のアストラル機械など) だけが対応し、圧縮段階 1 だけを加工できます。
- 圧縮シンギュラリティ 1 個の加工に、機械の 1 tick あたりの消費エネルギーの 2,147,483,647 倍を使います。圧縮段階が上がっても変わりません。

### MEシンギュラリティセル

AE2 の ME ドライブに入れるセルです。鉄インゴットが 100 億個入っていれば、ME ターミナルには鉄インゴット 100 億個と、その圧縮シンギュラリティ 4 個の両方が表示され、どちらでも出し入れできます。

- 63 種類まで入り、個数に上限はありません。
- セルワークベンチで、入れるアイテムを制限できます。反転カードにも対応しています。
- 手に持ってスニークしながら右クリックすると、ME ターミナルに表示する圧縮段階を切り替えられます。

InsaneAE の超次元MEストレージセルでも、圧縮段階 10 までは同じように出し入れできます。

## 設定

`config/astral_singularity-common.toml`

| 項目 | 既定 | 内容 |
|---|---|---|
| `maxCompressionTier` | 2147483647 | 圧縮段階の上限 |
| `processingEnergyMultiplier` | 1.0 | 圧縮シンギュラリティを加工するときの消費エネルギーの倍率。0 にすると消費しません |

## ビルド

JDK 17 以上が必要です。jar は `build/libs/` にできます。

```
./gradlew build
```

`tools/gametest.sh` で GameTest を実行します。`base` (Mekanism と AE2)、`noae2` (Mekanism だけ)、`astral` (Astral Mekanism & Energistics を追加) のように、入れる Mod の組み合わせを指定できます。

```
tools/gametest.sh base noae2 astral
```

## ライセンス

[MIT License](LICENSE)。ただし、MEシンギュラリティセルのテクスチャ (`item/singularity_cell.png`) は AE2 の素材を元にしているため CC BY-NC-SA 3.0 です。ほかの Mod を元にしたテクスチャの出典とライセンスは [CREDITS.md](CREDITS.md) にあります。
