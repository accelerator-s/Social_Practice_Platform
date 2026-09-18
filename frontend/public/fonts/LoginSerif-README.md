# Login heading font

`LoginSerif-Heavy.woff2` is a web subset of Adobe Source Han Serif SC Heavy.
Source: https://github.com/adobe-fonts/source-han-serif/tree/release/OTF/SimplifiedChinese
License: SIL Open Font License 1.1, retained in `SourceHanSerif-LICENSE.txt`.

Subset covers `欢迎回来欢迎加入知行山海找回账号密码` and printable ASCII. Body text uses the existing Noto Sans SC.
Rebuild after changing the welcome heading:

```sh
pyftsubset SourceHanSerifSC-Heavy.otf --text='欢迎回来欢迎加入知行山海找回账号密码' --unicodes=U+0020-007E --flavor=woff2 --output-file=LoginSerif-Heavy.woff2
```

`LoginHand-Light.woff2` is a subset of LXGW WenKai Light, used for the quote and signature.
Source: https://github.com/lxgw/LxgwWenKai/tree/main/fonts/TTF
License: SIL OFL 1.1, retained in `LXGWWenKai-OFL.txt`.
Subset: `以实践丈量山河，以行动连接校园。知行合一 山海可期`.
Both modified fonts have internal family/PostScript names changed to Login Serif / Login Hand.
