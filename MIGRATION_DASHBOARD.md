# لوحة متابعة نقل Classic Cue Tour Elite 4.2.0 إلى Axmol
**المسار الوحيد للنقل:** `rapid-v55`. الفرع `elite-v42` مرجع ثابت لا يُعدّل. فرع elite-v43 تجربة Java محفوظة وليس مسار النقل.
[![حالة آخر بناء](https://github.com/M0ody00/Pool-Legends-Android./actions/workflows/axmol.yml/badge.svg?branch=rapid-v55)](https://github.com/M0ody00/Pool-Legends-Android./actions?query=branch%3Arapid-v55)

[جميع عمليات البناء والاختبارات الحية](https://github.com/M0ody00/Pool-Legends-Android./actions?query=branch%3Arapid-v55) | [النسخة الأصلية المعتمدة](https://github.com/M0ody00/Pool-Legends-Android./actions/runs/45815972285/artifacts/15115263084) | [مرجع الكود](https://github.com/M0ody00/Pool-Legends-Android./tree/elite-v42)

## حالة النقل (لا تعني نجاح عملية بناء اكتمال التطابق)
| المرحلة | الحالة | دليل القبول |
|---|---|---|
| تثبيت V4.2.0 | ✅ مثبتة | commit b745449ba32ecd8a8898e1c8cfa3568a630c6232؛ run 45815972285؛ مقارنة 18/18 ملفًا أصليًا دون اختلاف |
| محرك Axmol وJNI | 🟡 جزئي | إصدار 5.4.2 اجتاز اختبارات 29/30/35، لكن الواجهة ليست مكافئة |
| نقل خلفيات الغرف وحواف الطاولات الأصلية | 🟡 الكود مرفوع/بانتظار QA | 7 غرف × 9 أصول من PVR/CCZ الأصلي؛ اختبارات crop/rotation/padding/hash؛ marker CLASSIC_NATIVE_RAILS_RENDERED 8/8 |
| نقل تركيب الطاولة بالكامل | ⬜ متبقي | قماش، cushions، pockets، sights، الهندسة، الألوان، جميع 7 غرف؛ مقارنة مرئية |
| نقل الواجهة الأصلية | ⬜ متبقي | القائمة، اختيار الغرف، 269 عصا، البحث، الفرز، المفضلة، inspector والمقارنة |
| نقل الوظائف الأصلية | 🟡 جزئي | Engine/Coach/MatchState الأصلية محفوظة؛ تكافؤ اللمس والتحكم والحالات والإعدادات والاقتصاد والأنماط والتقدم والحفظ والإعادة والتصدير غير مؤكد |
| منظومة التسريع | 🟡 جزئي | Fast-dev x86_64، phone-dev ARM64، Beta، stable gate؛ أول Gradle build 13m36s بذاكرة باردة؛ cache hits 0/1107؛ يجب قياس البناء التالي |
| Hot Reload | 🟡 إصلاح اختبار | parser tests ناجحة؛ فشل اختبار V5.5 بسبب scoped storage؛ إصلاح fixture على محاكي CI؛ لم يؤكد التشغيل بعد |
| المقارنة البصرية والوظيفية | ⬜ متبقي | نفس الأجهزة/الدقة/الحالة؛ الصور الأصلية والمقابلة؛ لا اعتماد دون مراجعة |
| تحسين الجرافيك والواقعية والأداء | 🔒 مؤجل | يبدأ بعد موافقة المستخدم على التطابق، لا قبله |
| إصدار مستقر | 🔒 محظور | جميع بنود التطابق + أجهزة OPPO/Huawei + توقيع ثابت؛ workflow يرفض stable حتى الموافقة |

## الأدلة المباشرة
- [V4.2.0 QA الكامل](https://github.com/M0ody00/Pool-Legends-Android./actions/runs/45815972285)
- [صور المرجع Android 11](https://github.com/M0ody00/Pool-Legends-Android./actions/runs/45815972285/artifacts/15115762992)
- [Axmol V5.4.2 smoke](https://github.com/M0ody00/Pool-Legends-Android./actions/runs/45851101680)
- [V5.5 build/failed scoped storage test](https://github.com/M0ody00/Pool-Legends-Android./actions/runs/45852805217)
- [سجل كل الاختبارات الحالية](https://github.com/M0ody00/Pool-Legends-Android./actions?query=branch%3Arapid-v55)

## بوابات القبول
- [x] حفظ الأصل وعدم استبدال مرجعه.
- [ ] التحقق من النقل الجزئي الأول وتشغيل جميع 7 غرف بنفس الأصول والقياسات.
- [ ] نقل كل شاشات TourView الأصلية إلى Axmol بنفس التدفقات والأزرار والتوزيع.
- [ ] مطابقة فيزياء التحكم، وضع البيضاء أول مباراة، السبين، الأسهم، تبديل العصا أثناء اللعب.
- [ ] مطابقة أنماط 8/9/10/snooker/carom، المراحل، التدريب، البطولات المحلية، الملف الشخصي، الإعدادات، الاقتصاد والحفظ والإعادة والتصدير.
- [ ] قرار موثق بشأن خيارات الشبكة القديمة وفق شرط offline؛ لا إسقاط مميزات بصمت.
- [ ] مقارنة الصور جنبًا إلى جنب: home، clubs، cue list/inspect، match، options، career، world hub، studio، coach، replay.
- [ ] تشغيل اختبارات السلوك الأصلية المكافئة على المحرك الجديد، Android 10/11/15؛ أجهزة فعلية.
- [ ] قياس تسريع البناء البارد/الدافئ، التأكد من Hot Reload، مراجعة توقيع ثابت.
- [ ] موافقة المستخدم على التطابق قبل أي إعادة تصميم.

**ملاحظة:** لوحة المراحل سجل هندسي يُحدّث مع الأدلة؛ علامة البناء ورابط Actions يعرضان حالة CI مباشرة. لا يوجد ادعاء بالتطابق الكامل أو نتيجة اختبار لم يكتمل. تجربة Java elite-v43 ليست الإصدار المستهدف.

### آخر إصلاح
- [Run 45856353767](https://github.com/M0ody00/Pool-Legends-Android./actions/runs/45856353767): توقف الفحص الأولي بسبب IndentationError في verify_apk.py، السطر 18، قبل تجميع المحرك. تم تصحيح المحاذاة فقط وإعادة تشغيل CI؛ نتيجة التحقق الجديدة غير مؤكدة بعد.
