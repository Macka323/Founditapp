# Found It

**Found It** е Android апликација за пријавување, пребарување, мапирање и враќање на изгубени и пронајдени предмети.

## Главни функционалности

- **Автентикација и сесија**: Најава со е-пошта и лозинка, регистрација на нов профил, ресетирање на лозинка и автоматско паметење на последната најавена сесија.
- **Пријавување предмети**: Објавување на пронајдени или изгубени предмети со фотографија (од камера или галерија), град, конкретна локација, пин на Google Maps, датум, опис и контакт информации.
- **Напредно пребарување**: Текстуално пребарување, филтрирање по статус (Сите / Пронајдени / Изгубени), град, радиус на мапа (во km), датумски опсег и сортирање.
- **Интерактивна Google Maps мапа**: Приказ на сите предмети со пинови, филтрирање на мапата, преглед на картичка за избран предмет и автоматски темен режим на мапата.
- **Мои предмети и профил**: Преглед и управување со сопствените пријави (уредување и бришење само од креаторот), уредување на профилот и избор на тема (System / Light / Dark).

---

## Технолошки стек и системски барања

| Категорија | Технологија / Верзија |
| :--- | :--- |
| **Програмски јазик** | Java 11 (`sourceCompatibility` / `targetCompatibility` = `JavaVersion.VERSION_11`) |
| **Android SDK** | `minSdk = 24` (Android 7.0 Nougat), `compileSdk = 37`, `targetSdk = 37` |
| **Build систем** | Gradle 9.6.0, Android Gradle Plugin 9.5.2 (Kotlin DSL + Version Catalog `gradle/libs.versions.toml`), ViewBinding |
| **UI и навигација** | Material Design Components (`1.10.0`), AndroidX AppCompat (`1.6.1`), ConstraintLayout (`2.1.4`), Fragments, RecyclerView, Edge-to-Edge, `ThemeManager` (System / Light / Dark) |
| **Локална база на податоци** | SQLite преку `SQLiteOpenHelper` (`foundit.db`, верзија 4) |
| **Мапи и геолокација** | Google Maps SDK for Android (`play-services-maps:18.1.0`), `secrets-gradle-plugin`, Haversine пресметка на растојание (`ItemLocationResolver`) |
| **Слики и безбедност** | `FileProvider`, `ExifInterface`, `LruCache` (8 MB) во `ImageStorageHelper`, SHA-256 хеширање на лозинки со `userId` во `UserSession` |
| **Дозволи** | `android.permission.CAMERA` (опционална, `android:required="false"`) |

---

## Архитектура на апликацијата

Апликацијата е организирана како едно-модуларна Android архитектура поделена на јасни логички слоеви:

1. **Application влез (`FoundItApp`)**: Се извршува при стартување на апликацијата и преку `ThemeManager.applySavedTheme(this)` ја применува зачуваната тема (System, Light или Dark).
2. **Presentation / UI слој**:
   - **Activities**: `LoginActivity` (влезна точка за најава/регистрација), `MainActivity` (главен контејнер со `Toolbar` и `BottomNavigationView`) и `DetailsActivity` (детален преглед на предмет).
   - **Fragments**: `HomeFragment`, `FoundItemsFragment`, `LostItemFragment`, `SearchFragment`, `MyProfileFragment`, `MapsFragment` и `MyItemsFragment`.
   - **DialogFragments**: `CreateAccountDialogFragment`, `ResetPasswordDialogFragment`, `ItemEditorDialogFragment`, `MapLocationPickerDialogFragment`, `DialogPhotoPicker` и `EditProfileDialogFragment`.
   - **Адаптери**: `myAdapter` (`RecyclerView.Adapter`) за прикажување на листите со предмети.
3. **Помошен / Доменски слој**:
   - `ItemFilter`: Чиста логика за текстуално пребарување, филтрирање по тип, град, датумски опсег и радиус, како и сортирање.
   - `ItemLocationResolver`: Резолвирање на координати за македонски градови и знаменитости и пресметка на Haversine растојание во километри.
   - `ImageStorageHelper`: Смалување на резолуцијата на сликите (до 1280px за предмети и 512px за аватари), корекција на EXIF ориентација, локално зачувување и `LruCache` кеширање.
   - `ThemeManager`: Зачувување на избраната тема во `SharedPreferences` и примена на темниот стил на Google Maps (`R.raw.map_style_dark`).
4. **Data / Persistence слој**:
   - `UserSession` и `ItemManager`: Singleton менаџери за автентикација, сесија и CRUD операции врз предметите со проверка на сопственост (`creatorUserId`).
   - `Database`: `SQLiteOpenHelper` (`foundit.db`, верзија 4) што ги одржува табелите `users`, `items` и `app_meta`.
   - **Модели**: `Item` и `User`.

### Слоевита архитектура

```mermaid
flowchart TD
    UI["Presentation / UI слој (Activities, Fragments, Dialogs, myAdapter)"]
    DOMAIN["Доменски / Помошен слој (ItemFilter, ItemLocationResolver, ImageStorageHelper, ThemeManager)"]
    DATA["Data / Persistence слој (UserSession, ItemManager, Database, Item, User)"]
    STORAGE["Складирање и сервиси (SQLite foundit.db, SharedPreferences, App Storage, Google Maps SDK)"]

    UI --> DOMAIN
    UI --> DATA
    DOMAIN --> DATA
    DATA --> STORAGE
    DOMAIN --> STORAGE
```

### Навигациски тек

```mermaid
flowchart LR
    APP["FoundItApp (onCreate)"] --> LOGIN["LoginActivity"]
    LOGIN -- "Нов корисник" --> REG["CreateAccountDialogFragment"]
    LOGIN -- "Заборавена лозинка" --> RESET["ResetPasswordDialogFragment"]
    LOGIN -- "Успешна најава / постоечка сесија" --> MAIN["MainActivity"]

    MAIN --> HOME["HomeFragment"]
    MAIN --> FOUND["FoundItemsFragment"]
    MAIN --> LOST["LostItemFragment"]
    MAIN --> SEARCH["SearchFragment"]
    MAIN --> PROFILE["MyProfileFragment"]
    MAIN -- "Toolbar / Quick Action" --> MAP["MapsFragment"]
    MAIN -- "Мои предмети" --> MYITEMS["MyItemsFragment"]

    HOME --> DETAILS["DetailsActivity"]
    FOUND --> DETAILS
    LOST --> DETAILS
    SEARCH --> DETAILS
    MYITEMS --> DETAILS
    MAP --> DETAILS

    HOME --> EDITOR["ItemEditorDialogFragment"]
    DETAILS --> EDITOR
    EDITOR --> MAPPICKER["MapLocationPickerDialogFragment"]
    EDITOR --> PHOTOPICKER["DialogPhotoPicker"]
    PROFILE --> EDITPROFILE["EditProfileDialogFragment"]
```

### Шема на SQLite базата

```mermaid
erDiagram
    users {
        INTEGER _id PK
        TEXT user_id UK
        TEXT normalized_email UK
        TEXT password_hash
        TEXT display_name
        TEXT email
        TEXT phone
        TEXT city
        INTEGER found_count
        INTEGER lost_count
        INTEGER avatar_index
        TEXT avatar_uri
    }

    items {
        INTEGER _id PK
        TEXT item_id UK
        TEXT name
        INTEGER image_index
        TEXT image_uri
        TEXT location
        INTEGER is_found
        TEXT description
        TEXT date
        TEXT contact_name
        TEXT contact_phone
        REAL latitude
        REAL longitude
        INTEGER sort_order
        TEXT creator_user_id
    }

    app_meta {
        TEXT meta_key PK
        TEXT meta_value
    }

    users ||--o{ items : "creates"
```

---

| Слој | Клучни класи | Одговорност |
| :--- | :--- | :--- |
| **Application** | `FoundItApp` | Примена на зачуваната тема при стартување |
| **Activities** | `LoginActivity`, `MainActivity`, `DetailsActivity` | Најава, главна навигација и детален приказ на предмет |
| **Fragments** | `HomeFragment`, `FoundItemsFragment`, `LostItemFragment`, `SearchFragment`, `MapsFragment`, `MyItemsFragment`, `MyProfileFragment` | Главни екрани и кориснички текови |
| **Dialogs & Adapter** | `ItemEditorDialogFragment`, `MapLocationPickerDialogFragment`, `DialogPhotoPicker`, `EditProfileDialogFragment`, `CreateAccountDialogFragment`, `ResetPasswordDialogFragment`, `myAdapter` | Форми, избирачи за мапа/слика и приказ на листи |
| **Помошни класи** | `ItemFilter`, `ItemLocationResolver`, `ImageStorageHelper`, `ThemeManager` | Филтрирање, координати/растојание, обработка на слики и теми |
| **Data** | `Database`, `ItemManager`, `UserSession`, `Item`, `User` | SQLite перзистенција, сесија, безбедност и модели |

---

## Инсталација (преку Android Studio)

### Предуслови

- **Android Studio** (нова верзија компатибилна со AGP 9.5+ и Gradle 9.6)
- **Android SDK Platform 37**
- **Git**
- **Android емулатор со Google Play Services** (за правилно прикажување на Google Maps) или физички Android уред со **Android 7.0 (API 24) или понов**

### Чекори за инсталација и стартување

1. **Клонирајте го репозиториумот**:
   ```bash
   git clone https://github.com/Macka323/Founditapp.git
   ```
2. **Отворете го проектот во Android Studio**:
   - Изберете `File -> Open` и одберете го клонираниот директориум (`Founditapp` / `FoundIt`).
3. **Синхронизирајте го Gradle**:
   - Кликнете на **Sync Project with Gradle Files** и почекајте да се преземат сите зависности.
4. **Изберете уред или емулатор**:
   - Креирајте или изберете AVD емулатор со **Google Play / Google APIs** системски имиџ, или поврзете физички Android уред со вклучен **USB Debugging**.
5. **Стартувајте ја апликацијата**:
   - Кликнете на копчето **Run (`▶`)** или притиснете `Shift + F10`.

---

## Упатство за користење

### 1. Најава, регистрација и ресетирање лозинка
- При првото отворање се појавува екранот за најава. Апликацијата автоматски ја памети последната најавена сесија, па при следното отворање директно ве носи на почетниот екран.
- Внесете **е-пошта** и **лозинка** (најмалку 6 карактери).
- Доколку не постои профил со таа е-пошта, автоматски се отвора дијалогот **Create Your Account** каде што ги внесувате вашето целосно име, телефонски број, град и избирате профилна слика.
- Ако сте ја заборавиле лозинката, кликнете на **Forgot password?** за да поставите нова лозинка за вашиот профил.

### 2. Почетен екран (Home)
- На почетниот екран ги гледате вашите статистики (**My Found** и **My Lost**).
- Преку **Quick Actions** можете веднаш да пријавите нов предмет, да ја отворите интерактивната мапа или да преминете на пребарување.
- Подолу се прикажани секциите **My Items** (вашите објави) и **Recent Reports** (најновите пријави од сите корисници).

### 3. Преглед на Пронајдени (Found) и Изгубени (Lost) предмети и Детали
- Преку долната навигација можете да ги прегледате сите **Found** или **Lost** предмети.
- Со клик на кој било предмет се отвора екранот **Item Details**, каде што ги гледате фотографијата, статусот, описот, локацијата и информациите за контакт.
- Копчето **View on Map** ве носи директно до точниот пин на мапата.
- Копчето **Contact Finder / Contact Owner** го отвора телефонскиот бирач за директен повик кон пријавувачот.
- Копчињата **Edit Item** и **Delete Item** се достапни само за корисникот што го креирал огласот.

### 4. Пријавување и уредување предмет
- Кликнете на акцијата за пријава од Home или од списоците за да го отворите формуларот **Report Item**.
- Изберете статус (**Found** или **Lost**), додадете фотографија (преку камера, галерија или без слика), внесете назив, изберете град (од листата на 10 македонски градови) и конкретна локација.
- Кликнете **Choose on Map** за да поставите или поместите пин на точната локација на мапата.
- Внесете датум, опис и контакт податоци, потоа потврдете со **Post Item** (или **Save Changes** при уредување).

### 5. Пребарување и филтрирање (Search)
- Користете го полето за пребарување за да барате по назив, опис или локација.
- Дополнително можете да филтрирате по:
  - **Статус**: All / Found / Lost
  - **Град**: All Cities или конкретен град
  - **Локација на мапа и радиус**: Избор на точка на мапата и радиус во километри
  - **Датумски опсег**: Од датум – До датум
  - **Сортирање**: Најнови прво, Најстари прво или Име (A–Z)
- Со копчето **Reset** ги враќате сите филтри на почетните вредности.

### 6. Интерактивна мапа (Items Map)
- Отворете ја мапата преку иконата во горниот алатник или од почетниот екран.
- Филтрирајте ги пиновите на мапата (**All**, **Found**, **Lost**) и користете го копчето **Fit all pins** за преглед на сите локации одеднаш.
- Со клик на пин се прикажува прегледна картичка од која можете директно да ги отворите деталите за предметот.
- Мапата автоматски се прилагодува на темен режим кога апликацијата е во **Dark Mode**.

### 7. Мој профил и поставки за изглед (Profile)
- Во табот **Profile** можете да ги видите вашите лични податоци и бројот на пријавени пронајдени и изгубени предмети.
- Можете да го уредите профилот (**Edit Profile**), да ја промените профилната слика, да ја ресетирате лозинката (**Reset Password**), да изберете тема (**System**, **Light**, **Dark**) или да се одјавите (**Logout**).
