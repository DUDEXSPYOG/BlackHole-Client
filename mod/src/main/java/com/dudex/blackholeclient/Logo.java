package com.dudex.blackholeclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import javax.xml.bind.DatatypeConverter;

/** The Blackhole logo, kept as text so that no picture file has to be uploaded */
final class Logo {
    private static ResourceLocation texture;

    private static final String PNG =
            "iVBORw0KGgoAAAANSUhEUgAAAIAAAACACAQAAABpN6lAAAAMU0lEQVR42u2cv3rbuBLFf7vrxiVumRKvgC1viTwC8wh0eUuq3NtR" +
            "7e2oR5AeQWy3M9vtxDad0LqbW2AIgbKV+A8Ue7Mkv3xJZIvkHAAzZ84M+Ivwzz5+ZQFgAWABYAFgAWABYAFgAWABYAFgAWABYAFg" +
            "AWABYAFgAWABYAFgAWAB4J9z3HzIpzKAxWIAQwAgEBgZf3YADBaHOfs0QmABw6j/K3T88mEKIx6HwehYDxdH25YF4WMAYPDUGGCk" +
            "p//uRLdQajG8PwAGT4UDenqGZxpmCYVmgbznaaWVezmIyFFqsS/6rhNT4hne0/hG7iUeR6lf/H3zdwbASiWdHNX4wyvMjxAUeJb3" +
            "8AGWmgqDITCyY1c+un9kH1Dpqhc5SvPCdX+F88fOAEuNxwGwo6cnKPmx6tevxPc+Rhj0VFRKdXb0BCwWh8Wo6ZHzjYkMDT8TAJ4G" +
            "p9x+w4BXrh9HPB91o3/iz0JZ6vvjcgGDzShro0zPMLICNX+kZ/cNAy0Onk2OPtQMcPjMu7dUWAKGkTXgsAyMDGl8wzehDMUGJfwY" +
            "ACw1Pb3+u8Vj1PwNoy6E6ZHiOTIwXHessTgclpHdybtcAwDDlh0bvWmHV18fWDOq0zPqAeZHhOE0cyI0JSHweDywY6MgXCG2NnKf" +
            "WNpeRI5yFJGjtFLLVg7KAOPn+Snp8y7xg0qqMoxvxkMPykKuwgNaaj4rui11+nxgxGO/u+Lj8hjodaIaPEGX07e/Zc4kFJOF1/Pf" +
            "jU+2ZlUaAM+ens/q+ZtkUCBgM9PNE98N6Xfj3ztlC4Yaw/rMkCiZTbKZVV9CJp/1DOmu4dFS2uMJ3JUFwHAPfGYEatpHhoZk/Djj" +
            "fAanQlg489YDKwYMLZa7zDfY9I05eCadk7gSMjc7zoZqi2FdmueLtIIgXte9ZCt7+t/+yXVtpMrS49xLePUm9+JSImzFihP7pH8w" +
            "YqWSfco3nHippJV29ttWjnKUrqT5Ru7lKFYQo27m3PyjtGrOpdNLq795TFAcxAlipJXuhZJJKyJH2YoXL400s3tbOYpIW3IJVGxZ" +
            "swJaGsJsghpgk0LP94JVQ6XMAeUPK3YYWgZ2hLTiTbZYxrQMhsxbtDTAikHd74l3evYE7m6KOkDolQaF2co3BFbKDL5/jNzR0ykE" +
            "hoClJdDTU2Ex+DO/H5RDjIBjYJ2utcJjsRpP8ohQExjob4qSjJEeqGeUM5r/5RmBLD92DOyVPkcIOpVMo/ML6Zycn8MR2NDjqDOw" +
            "xxQpyOafx2PYEW4Kjr9lA3jqbPrHCXz3QvPjg38+g6BO5jKb/CGpCoZal8gpLjllkzYLhYYWE9nqrwUBCOx0/JmZ/+UV5k8QjCnE" +
            "heQT4mQPSqitRvpBQ56bpdYtlpEBS8jWf4ej5w7KARBvPOBx2chA4O4NssbIlxl/2PGZO3oGvvA7K4XH4FIlMcIypGVZEVgBNkuA" +
            "aioGvuhVC4VAJ0fpxCj3P0Xz5s1XrlMIFWUCXvYa0Jwc9KcH2WvoPWb33ItIJ04aZRDxeiKHkxZZCgAv99KIz+J/fKwSicwE6lFE" +
            "toIY6ZRuIV2C5l6h2KpxRrYispVa6sz8JsFYGIBKWqmlmQFwlKoQuMdEjiIpssmoyB0PaSbs1XwrexG5l0aqzNxWRPbzQSkFQC21" +
            "JruSjX+pq29TwnxQQhvrQlUqrUTQp9F3chCRvTQz0t0kop6d1+wP2BS7Uk+lfAI8O+V6nk6DYAyKO1b6+RbYMCgviQ50j+PuiWd6" +
            "s/ObZkAltTqiaVWWzDIOKTU66D3rdK94typVHA9ylE5cVnTxspX90wW4tz5Ylf72Umc1nycm2xtVJknplBUn3SzDnBQkL3sROUid" +
            "5YlWGtlffpqbonprrsqULWr0mWrYUGfcYGSj3L+hZWCtQshEz1pCpiQUrwuYM1HKJN5WFoCJB1rapCxFdh+JlqdVsrM744FrLcBd" +
            "BQCTWHfIxK6Ym41XACBkEMPIWpl/RY1JTvAkmcHmezT85s2P5Qha7swXQGl9f15AiT5/zYihocayY53NuSkFWl27NBaA5qyydx0A" +
            "YmWJs4kftd2BHZvsjv5MFLkaAJYay8CGgFcQQiprlhRa6iSBxIm/wdBQaaa3mY29eb7xLwHg3KxJgJhcTq/I541sZTrIvJbUY2SJ" +
            "/YOOmlrlj3Nzx/LVYaMV/LmeMhlfU9Mz6iiZYgA4PHW6zlRCD1galdiiAwxPCO9FAfC4VOiMcDRYduw0t3aMaZROio19U023os5U" +
            "/8CaNYaaisCgdx6TWHLF/gBLBfSZwFDjGVSKsLQYBpzqa0NyVQGjQuRbmmjipN/oSNcYNkkVevWIPx8Ao+avM1ZVa4V/BCoaHANG" +
            "uzy/QCqDR5VmeOGUt7P1PjLSq8mOGsuovmdqoLkqAI5KtdkJjpqKkZUKzK3KyhbLyIZN6uQ26QovcXZNpiXG5rmNZnbR9DEttEDP" +
            "eFYKpXSbXCuHWSbtZJulN1Y1mn2SPmqVqKqsqnN4VgucmakIIgdp9L5etnIv99KJkzqT2Q7SSiNdIbHlyRmwxbJSVxMnXYtlpSmH" +
            "ZYsj0Kfy8xpDoy3uIW1ysDRRd/1ms4LL/PxOg5pRPxC0SI5WAk6h0BZsm3mU33dyzEQkI166rJl1Gv1OOh3pThArWx2RLpOvjk+W" +
            "QK14adLsmcZ1m363kr0cs5mQq4LxzvH77hozICaUv6eitcFQYbPCRoWf1doDXtdoXJNrrLbERE9xl65jsdobZmYMf3J1lkYZ/Oas" +
            "kF3jkmtFuUCxGZAD0FGzSRmV0QhfZ+ZP/Zy9hrs41bcMWg3oZy0QgRpL0Ih+3ikwsEtbI+KOgdjS8JjIVjNzd1qEKb4EahWdT87J" +
            "SyPHrN/HipdOFZdGWtnOpvFJnc114fPjKHtppUrS9bQc9lJfkNDrWan8XhA3e9JCS6CmY8icVqUjCHcJ62n8jU7ykT7x/zhGNqsI" +
            "cTbVw9l2GEOlO0ViehMu8NB2Nm96vctQtlO0UuEoZDF80BU5zDz3yI6KSqM1Sk7OW5Pmhs/zNZe1w/SsnujembexnLqMDD1rXQB9" +
            "SQAsHUYpTt7ket7JN+hPeq3EuYvSRdCOv5GQ6nZmFvKmn347C9lmzDKkLN+XFNxutJ7bZ00FNuu5sFSJEQR2WIwCce7Pp+RkzFrT" +
            "jPZmniq846Nmpe+bfxqAXVaGLwaAVdL7OPsfGPB0swk3vqBaPBk/Mmjb2/Mnbk2bmW90AQza2VEUAKcj81ROvaKmZq8s7XLr+qlp" +
            "4bTh1ahQYpVLGOpntslU2lgfZi0wkwP0WXZaEIAw01RGnLqvqbs3Oj6ybQ258WHW5mgwOtp16gyOn3fUKc25rAT4sygy9RgNGp16" +
            "KNku39BgHlXNnO7UDZr5OzWFRw2p+UaXyRM4JUWGLgE3b4N93BnucFTJ+PPYsuMOcOz1XwUBcOy1HSU8SolNSnjGCx25IRv/+RqO" +
            "DTOGBp/qB/PWuSHtEDZJ9gyPyi0Bw05DdEfNvwrvINGujrO2gbMNiuZVZVOv33PSKUec/jzNEU+fH+R+xv6cXmf/yh2G3zh/++OB" +
            "v3B84pOyv69nCD3wwMMrkP0K3AIPfOVPBm75pNH8QT+fn4Zbbrkl8KcyjcADhsAdfwLwHx74b+ka/m9/wFd6bjF84t9UaRM73F40" +
            "3PAAGG550H9fokS33PLAAyN/8ZWA4ROf9NP8erdA4KvuIvp3tsliUiY8lv+V30B1apWNopfNNLmJq4VZZSCk9vfwin38LvED82iv" +
            "yFRT9Oo4jWYJkZztM5HmipumXHJ9c04wOcLJHYY3dpWaLDyGTOwccLrJwjCw0pBnqLJujx+2a8y8reTwIkAqPCODirEG6LPsxBcv" +
            "t//AjZPf0m5M2voQ55ZV86fa75xq/Y13jk4JkckI0dTmahKJcrr2Tz0f/DxbZ01SBudscsovPJWSpZ71dVb7+75GJzyxXSrMtjTG" +
            "ObKZVfp/st3jl+ZGpZsZYx2Qn/0FCueEOb5J5HhRFL3yWa6V8bWvUTmqzvxOQ3BTLJIPL+wu88o7x2wf7zscpXzA89/tZLKa4FQP" +
            "fMejnBN0z1Drjb4xLO7gec5Ls/5WUcBeEEcmGWV6T9ykHQU+wFF67/BJQ5p/klcM+BimX/MFCjaTs0k55Acy+yO+T5DlnaILAAsA" +
            "CwALAAsACwALAAsACwALAAsACwALAAsACwALAAsACwALAAsACwDXPv4PoQx9M6vIK8MAAAAASUVORK5CYII=";

    static ResourceLocation texture() {
        if (texture == null) {
            try {
                byte[] bytes = DatatypeConverter.parseBase64Binary(PNG);
                texture = Minecraft.getMinecraft().getTextureManager().getDynamicTextureLocation(
                        "blackhole_logo", new DynamicTexture(ImageIO.read(new ByteArrayInputStream(bytes))));
            } catch (IOException e) {
                texture = new ResourceLocation("textures/misc/unknown_pack.png");
            }
        }
        return texture;
    }
}
