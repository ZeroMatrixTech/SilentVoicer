# Third-party notices / 第三方声明

## Jade

- Project: **Jade**
- Author: Snownee and contributors
- Source: https://github.com/Snownee/Jade
- License: **CC BY-NC-SA 4.0**
  - License text: https://github.com/Snownee/Jade/blob/26.3-fabric/LICENSE.md
  - Summary: https://creativecommons.org/licenses/by-nc-sa/4.0/

Silent Voicer includes an optional client-side compatibility adapter for Jade. It uses Jade's published plugin API (for example `IWailaPlugin`, `IWailaClientRegistration`, `Accessor`, `BlockAccessor`, `EntityAccessor` and `IWailaConfig`) and only observes Jade's render result.

Silent Voicer does **not** bundle Jade's source code, compiled classes, assets or a nested Jade jar. Jade is not a required dependency. This integration is not endorsed by or affiliated with Jade.

Optional adapter files:

- `src/main/java/com/silentvoicer/compat/jade/SilentVoicerJadePlugin.java`
- `src/client/java/com/silentvoicer/compat/jade/JadeClientPlugin.java`
- `src/client/java/com/silentvoicer/compat/jade/JadeTargetIcon.java`

Jade's own copyright and license apply to Jade's Licensed Material. This notice gives attribution and a license link; it does not grant additional rights to Jade or change any third-party license.
