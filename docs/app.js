const GITHUB_REPO = "JavaRoot1337/JQuests";
const RELEASES_API = `https://api.github.com/repos/${GITHUB_REPO}/releases?per_page=15`;
const RELEASES_PAGE = `https://github.com/${GITHUB_REPO}/releases`;
const RELEASES_LATEST_URL = `https://github.com/${GITHUB_REPO}/releases/latest`;
const CACHE_KEY = "jq_github_releases_v1";
const CACHE_TTL_MS = 5 * 60 * 1000;

const TEX = (name) => `assets/tex/${name}.png`;
const PLURAL_RU = new Intl.PluralRules("ru-RU");

function pluralRu(count, one, few, many) {
  const rule = PLURAL_RU.select(count);
  if (rule === "one") {
    return one;
  }
  if (rule === "few") {
    return few;
  }
  return many;
}

const TEX_NAMES = {
  iron_pickaxe: "Железная кирка",
  wheat: "Пшеница",
  deepslate_iron_ore: "Железная руда глубинного сланца",
  fishing_rod: "Удочка",
  emerald: "Изумруд",
  stone_bricks: "Каменные кирпичи",
  netherrack: "Незерак",
  azalea_top: "Цветущая азалия",
  blaze_rod: "Огненный стержень",
  basalt_side: "Базальт",
  redstone: "Редстоун",
  iron_sword: "Железный меч",
  elytra: "Элитры",
  netherite_ingot: "Незеритовый слиток",
  diamond: "Алмаз",
  iron_ingot: "Железный слиток",
  experience_bottle: "Пузырёк опыта",
  golden_carrot: "Золотая морковь",
  sponge: "Губка",
  prismarine_shard: "Осколок призмарина",
  enchanted_book: "Чародейская книга",
  obsidian: "Обсидиан",
  netherite_scrap: "Незеритовый лом",
  gold_ingot: "Золотой слиток",
  shulker_shell: "Панцирь шалкера",
  firework_rocket: "Ракета",
  purple_shulker_box: "Шалкеровый ящик",
  baked_potato: "Печёный картофель",
  bread: "Хлеб",
  carrot: "Морковь",
  cooked_beef: "Стейк",
  cooked_chicken: "Жареная курица",
  cooked_cod: "Жареная треска",
  cooked_salmon: "Жареный лосось",
  cooked_porkchop: "Жареная свинина",
  pumpkin_pie: "Тыквенный пирог",
  potion: "Зелье",
  glass_bottle: "Пузырёк",
  compass: "Компас",
  book: "Книга",
  writable_book: "Книга с пером",
  name_tag: "Бирка",
  copper_ingot: "Медный слиток",
  ender_eye: "Око Края",
  chest_front: "Бочка",
  comparator: "Компаратор",
  paper: "Бумага",
  repeater: "Повторитель",
  coal: "Уголь",
  honeycomb: "Пчелиные соты",
  shears: "Ножницы",
  bone: "Кость",
  totem_of_undying: "Тотем бессмертия",
  bell: "Колокол",
  campfire: "Костёр",
  brewing_stand: "Зельеварка",
  milk_bucket: "Ведро молока",
  honey_bottle: "Бутылочка мёда",
  golden_apple: "Золотое яблоко",
  flint_and_steel: "Огниво",
  jukebox_top: "Проигрыватель",
  anvil: "Наковальня",
  minecart: "Вагонетка",
  oak_boat: "Дубовая лодка",
  spyglass: "Подзорная труба",
  crafting_table_front: "Верстак",
  command_block_front: "Командный блок"
};

const STAGES = [
  {
    n: 1,
    title: "Большой Заказ",
    icon: "iron_pickaxe",
    req: 32,
    count: 50,
    bonus: [
      { tex: "diamond", name: "Алмаз", amount: 6 },
      { tex: "iron_ingot", name: "Железный слиток", amount: 16 },
      { tex: "experience_bottle", name: "Пузырёк опыта", amount: 48 }
    ],
    samples: [
      { id: "01-01", title: "Съешь - печёный картофель", tex: "baked_potato", type: "Еда", target: 50 },
      { id: "01-02", title: "Выпей - ночное зрение", tex: "potion", type: "Зелья", target: 20 },
      { id: "01-03", title: "Скрафти - факелы", tex: "coal", type: "Крафт", target: 320 },
      { id: "01-04", title: "Забери из обычной печи - стекло", tex: "glass_bottle", type: "Переплавка", target: 160 }
    ]
  },
  {
    n: 2,
    title: "Хутор На Запас",
    icon: "wheat",
    req: 32,
    count: 50,
    bonus: [
      { tex: "diamond", name: "Алмаз", amount: 5 },
      { tex: "golden_carrot", name: "Золотая морковь", amount: 24 },
      { tex: "experience_bottle", name: "Пузырёк опыта", amount: 64 }
    ],
    samples: [
      { id: "02-01", title: "Съешь - хлеб", tex: "bread", type: "Еда", target: 50 },
      { id: "02-02", title: "Выпей - скорость", tex: "potion", type: "Зелья", target: 20 },
      { id: "02-03", title: "Скрафти - дубовые люки", tex: "crafting_table_front", type: "Крафт", target: 320 },
      { id: "02-04", title: "Забери из обычной печи - древесный уголь", tex: "coal", type: "Переплавка", target: 160 }
    ]
  },
  {
    n: 3,
    title: "Шахтёрская Смена",
    icon: "deepslate_iron_ore",
    req: 32,
    count: 50,
    bonus: [
      { tex: "diamond", name: "Алмаз", amount: 7 },
      { tex: "redstone", name: "Редстоун", amount: 16 },
      { tex: "experience_bottle", name: "Пузырёк опыта", amount: 64 }
    ],
    samples: [
      { id: "03-01", title: "Съешь - морковь", tex: "carrot", type: "Еда", target: 55 },
      { id: "03-02", title: "Выпей - огнестойкость", tex: "potion", type: "Зелья", target: 22 },
      { id: "03-03", title: "Скрафти - обычные рельсы", tex: "minecart", type: "Крафт", target: 352 },
      { id: "03-04", title: "Забери из обычной печи - кирпичи", tex: "stone_bricks", type: "Переплавка", target: 176 }
    ]
  },
  {
    n: 4,
    title: "Прибрежный Промысел",
    icon: "fishing_rod",
    req: 32,
    count: 50,
    bonus: [
      { tex: "diamond", name: "Алмаз", amount: 5 },
      { tex: "sponge", name: "Губка", amount: 4 },
      { tex: "prismarine_shard", name: "Осколок призмарина", amount: 24 }
    ],
    samples: [
      { id: "04-01", title: "Съешь - жареная курица", tex: "cooked_chicken", type: "Еда", target: 55 },
      { id: "04-02", title: "Выпей - водное дыхание", tex: "potion", type: "Зелья", target: 22 },
      { id: "04-03", title: "Скрафти - дубовые ступени", tex: "oak_boat", type: "Крафт", target: 352 },
      { id: "04-04", title: "Забери из обычной печи - гладкий камень", tex: "stone_bricks", type: "Переплавка", target: 176 }
    ]
  },
  {
    n: 5,
    title: "Торговый Город",
    icon: "emerald",
    req: 32,
    count: 50,
    bonus: [
      { tex: "diamond", name: "Алмаз", amount: 5 },
      { tex: "enchanted_book", name: "Чародейская книга", amount: 1 },
      { tex: "experience_bottle", name: "Пузырёк опыта", amount: 80 }
    ],
    samples: [
      { id: "05-01", title: "Съешь - печёный картофель", tex: "baked_potato", type: "Еда", target: 60 },
      { id: "05-02", title: "Выпей - прыгучесть", tex: "potion", type: "Зелья", target: 24 },
      { id: "05-03", title: "Скрафти - бочки", tex: "chest_front", type: "Крафт", target: 128 },
      { id: "05-04", title: "Забери из обычной печи - терракота", tex: "stone_bricks", type: "Переплавка", target: 192 }
    ]
  },
  {
    n: 6,
    title: "Каменный Перевал",
    icon: "stone_bricks",
    req: 32,
    count: 50,
    bonus: [
      { tex: "diamond", name: "Алмаз", amount: 7 },
      { tex: "obsidian", name: "Обсидиан", amount: 16 },
      { tex: "experience_bottle", name: "Пузырёк опыта", amount: 80 }
    ],
    samples: [
      { id: "06-01", title: "Съешь - жареная треска", tex: "cooked_cod", type: "Еда", target: 60 },
      { id: "06-02", title: "Выпей - ночное зрение", tex: "potion", type: "Зелья", target: 24 },
      { id: "06-03", title: "Скрафти - медные блоки", tex: "copper_ingot", type: "Крафт", target: 384 },
      { id: "06-04", title: "Забери из обычной печи - медные слитки", tex: "copper_ingot", type: "Переплавка", target: 192 }
    ]
  },
  {
    n: 7,
    title: "Нижние Штольни",
    icon: "netherrack",
    req: 32,
    count: 50,
    bonus: [
      { tex: "diamond", name: "Алмаз", amount: 7 },
      { tex: "netherite_scrap", name: "Незеритовый лом", amount: 2 },
      { tex: "experience_bottle", name: "Пузырёк опыта", amount: 96 }
    ],
    samples: [
      { id: "07-01", title: "Съешь - жареный лосось", tex: "cooked_salmon", type: "Еда", target: 65 },
      { id: "07-02", title: "Выпей - водное дыхание", tex: "potion", type: "Зелья", target: 26 },
      { id: "07-03", title: "Скрафти - бумага", tex: "paper", type: "Крафт", target: 320 },
      { id: "07-04", title: "Забери из обычной печи - стекло", tex: "glass_bottle", type: "Переплавка", target: 208 }
    ]
  },
  {
    n: 8,
    title: "Сад И Мастерская",
    icon: "azalea_top",
    req: 32,
    count: 50,
    bonus: [
      { tex: "diamond", name: "Алмаз", amount: 6 },
      { tex: "sponge", name: "Губка", amount: 6 },
      { tex: "experience_bottle", name: "Пузырёк опыта", amount: 96 }
    ],
    samples: [
      { id: "08-01", title: "Съешь - хлеб", tex: "bread", type: "Еда", target: 70 },
      { id: "08-02", title: "Выпей - скорость", tex: "potion", type: "Зелья", target: 28 },
      { id: "08-03", title: "Скрафти - кирпичные ступени", tex: "stone_bricks", type: "Крафт", target: 256 },
      { id: "08-04", title: "Свари - скорость длительная", tex: "brewing_stand", type: "Зельеварение", target: 42 }
    ]
  },
  {
    n: 9,
    title: "Кордон Незера",
    icon: "blaze_rod",
    req: 32,
    count: 50,
    bonus: [
      { tex: "diamond", name: "Алмаз", amount: 7 },
      { tex: "netherite_scrap", name: "Незеритовый лом", amount: 2 },
      { tex: "gold_ingot", name: "Золотой слиток", amount: 32 }
    ],
    samples: [
      { id: "09-01", title: "Съешь - стейк", tex: "cooked_beef", type: "Еда", target: 75 },
      { id: "09-02", title: "Выпей - огнестойкость", tex: "potion", type: "Зелья", target: 30 },
      { id: "09-03", title: "Скрафти - факелы душ", tex: "campfire", type: "Крафт", target: 288 },
      { id: "09-04", title: "Забери из печи - кирпичи Нижнего мира", tex: "netherrack", type: "Переплавка", target: 240 }
    ]
  },
  {
    n: 10,
    title: "Базальтовый Рубеж",
    icon: "basalt_side",
    req: 32,
    count: 50,
    bonus: [
      { tex: "diamond", name: "Алмаз", amount: 7 },
      { tex: "netherite_scrap", name: "Незеритовый лом", amount: 2 },
      { tex: "experience_bottle", name: "Пузырёк опыта", amount: 96 }
    ],
    samples: [
      { id: "10-01", title: "Съешь - жареная свинина", tex: "cooked_porkchop", type: "Еда", target: 80 },
      { id: "10-02", title: "Выпей - сила", tex: "potion", type: "Зелья", target: 32 },
      { id: "10-03", title: "Скрафти - незерские кирпичи", tex: "netherrack", type: "Крафт", target: 512 },
      { id: "10-04", title: "Забери из обычной печи - гладкий камень", tex: "stone_bricks", type: "Переплавка", target: 256 }
    ]
  },
  {
    n: 11,
    title: "Цех Автоматики",
    icon: "redstone",
    req: 32,
    count: 50,
    bonus: [
      { tex: "diamond", name: "Алмаз", amount: 7 },
      { tex: "enchanted_book", name: "Чародейская книга", amount: 1 },
      { tex: "experience_bottle", name: "Пузырёк опыта", amount: 128 }
    ],
    samples: [
      { id: "11-01", title: "Съешь - золотая морковь", tex: "golden_carrot", type: "Еда", target: 85 },
      { id: "11-02", title: "Выпей - замедленное падение", tex: "potion", type: "Зелья", target: 34 },
      { id: "11-03", title: "Скрафти - редстоуновые повторители", tex: "repeater", type: "Крафт", target: 64 },
      { id: "11-04", title: "Забери из обычной печи - гладкий кварц", tex: "comparator", type: "Переплавка", target: 272 }
    ]
  },
  {
    n: 12,
    title: "Крепостной Дозор",
    icon: "iron_sword",
    req: 32,
    count: 50,
    bonus: [
      { tex: "diamond", name: "Алмаз", amount: 8 },
      { tex: "enchanted_book", name: "Чародейская книга", amount: 1 },
      { tex: "shulker_shell", name: "Панцирь шалкера", amount: 2 },
      { tex: "experience_bottle", name: "Пузырёк опыта", amount: 128 }
    ],
    samples: [
      { id: "12-01", title: "Съешь - тыквенный пирог", tex: "pumpkin_pie", type: "Еда", target: 90 },
      { id: "12-02", title: "Выпей - лечение", tex: "potion", type: "Зелья", target: 36 },
      { id: "12-03", title: "Скрафти - каменные кнопки", tex: "stone_bricks", type: "Крафт", target: 576 },
      { id: "12-04", title: "Свари - лечение II", tex: "brewing_stand", type: "Зельеварение", target: 54 }
    ]
  },
  {
    n: 13,
    title: "Дальний Край",
    icon: "elytra",
    req: 32,
    count: 50,
    bonus: [
      { tex: "elytra", name: "Элитры", amount: 1 },
      { tex: "enchanted_book", name: "Чародейская книга", amount: 1 },
      { tex: "firework_rocket", name: "Ракета", amount: 128 },
      { tex: "experience_bottle", name: "Пузырёк опыта", amount: 128 }
    ],
    samples: [
      { id: "13-01", title: "Съешь - стейк", tex: "cooked_beef", type: "Еда", target: 95 },
      { id: "13-02", title: "Выпей - сила II", tex: "potion", type: "Зелья", target: 38 },
      { id: "13-03", title: "Скрафти - ракеты без звёздочек", tex: "firework_rocket", type: "Крафт", target: 608 },
      { id: "13-04", title: "Забери из обычной печи - стекло", tex: "glass_bottle", type: "Переплавка", target: 304 }
    ]
  },
  {
    n: 14,
    title: "Гранд-Мастер SMP",
    icon: "netherite_ingot",
    req: 32,
    count: 50,
    bonus: [
      { tex: "netherite_ingot", name: "Незеритовый слиток", amount: 1 },
      { tex: "purple_shulker_box", name: "Шалкеровый ящик", amount: 2 },
      { tex: "diamond", name: "Алмаз", amount: 10 },
      { tex: "experience_bottle", name: "Пузырёк опыта", amount: 192 }
    ],
    samples: [
      { id: "14-01", title: "Съешь - золотая морковь", tex: "golden_carrot", type: "Еда", target: 100 },
      { id: "14-02", title: "Выпей - длительное ночное зрение", tex: "potion", type: "Зелья", target: 40 },
      { id: "14-03", title: "Скрафти - ступени из пурпура", tex: "purple_shulker_box", type: "Крафт", target: 640 },
      { id: "14-04", title: "Забери из обычной печи - гладкий камень", tex: "stone_bricks", type: "Переплавка", target: 320 }
    ]
  }
];

const QUEST_TYPES = [
  { id: "EAT", name: "Еда", cat: "craft", tex: "cooked_beef" },
  { id: "DRINK", name: "Зелья", cat: "craft", tex: "potion" },
  { id: "CRAFT", name: "Крафт", cat: "craft", tex: "crafting_table_front" },
  { id: "SMELT", name: "Переплавка", cat: "craft", tex: "coal" },
  { id: "SMOKE", name: "Коптильня", cat: "craft", tex: "cooked_porkchop" },
  { id: "CAMPFIRE_COOK", name: "Костёр", cat: "craft", tex: "campfire" },
  { id: "BREW", name: "Зельеварение", cat: "craft", tex: "brewing_stand" },
  { id: "ENCHANT", name: "Зачарование", cat: "craft", tex: "enchanted_book" },
  { id: "RENAME", name: "Переименование", cat: "craft", tex: "anvil" },
  { id: "DISENCHANT", name: "Снятие чар", cat: "craft", tex: "book" },
  { id: "STONECUT", name: "Камнерез", cat: "craft", tex: "stone_bricks" },
  { id: "LOOM", name: "Ткацкий станок", cat: "craft", tex: "paper" },
  { id: "TRIM", name: "Отделка брони", cat: "craft", tex: "netherite_ingot" },
  { id: "COPY_MAP", name: "Копирование карт", cat: "craft", tex: "compass" },
  { id: "SIGN_BOOK", name: "Книги", cat: "craft", tex: "writable_book" },
  { id: "MINE", name: "Добыча", cat: "world", tex: "deepslate_iron_ore" },
  { id: "PLACE", name: "Строительство", cat: "world", tex: "spruce_planks" },
  { id: "PLANT", name: "Посадка", cat: "world", tex: "carrot" },
  { id: "HARVEST", name: "Сбор урожая", cat: "world", tex: "wheat" },
  { id: "GROW_TREE", name: "Выращивание деревьев", cat: "world", tex: "azalea_top" },
  { id: "TILL", name: "Вспашка", cat: "world", tex: "iron_pickaxe" },
  { id: "STRIP", name: "Обтёска брёвен", cat: "world", tex: "spruce_planks" },
  { id: "WAX", name: "Вощение меди", cat: "world", tex: "honeycomb" },
  { id: "SCRAPE", name: "Очистка меди", cat: "world", tex: "copper_ingot" },
  { id: "BUCKET_FILL", name: "Наполнение вёдер", cat: "world", tex: "milk_bucket" },
  { id: "FISH_RELEASE", name: "Выпуск рыбы", cat: "world", tex: "cooked_cod" },
  { id: "IGNITE", name: "Розжиг костра", cat: "world", tex: "flint_and_steel" },
  { id: "EXTINGUISH", name: "Тушение костра", cat: "world", tex: "campfire" },
  { id: "FISH", name: "Рыбалка", cat: "world", tex: "fishing_rod" },
  { id: "KILL", name: "Охота", cat: "combat", tex: "iron_sword" },
  { id: "BLOCK_SHIELD", name: "Блок щитом", cat: "combat", tex: "obsidian" },
  { id: "TARGET", name: "Стрельба по мишени", cat: "combat", tex: "spyglass" },
  { id: "REFLECT", name: "Отражение удара", cat: "combat", tex: "blaze_rod" },
  { id: "TOTEM", name: "Тотем бессмертия", cat: "combat", tex: "totem_of_undying" },
  { id: "TAME", name: "Приручение", cat: "social", tex: "bone" },
  { id: "BREED", name: "Разведение", cat: "social", tex: "golden_carrot" },
  { id: "SHEAR", name: "Стрижка овец", cat: "social", tex: "shears" },
  { id: "DYE", name: "Окраска овец", cat: "social", tex: "sponge" },
  { id: "MILK", name: "Дойка", cat: "social", tex: "milk_bucket" },
  { id: "HONEY", name: "Сбор мёда", cat: "social", tex: "honey_bottle" },
  { id: "CURE", name: "Лечение жителя", cat: "social", tex: "golden_apple" },
  { id: "TRADE", name: "Торговля", cat: "social", tex: "emerald" },
  { id: "BARTER", name: "Бартер с пиглинами", cat: "social", tex: "gold_ingot" },
  { id: "TURN_IN", name: "Сдача предметов", cat: "social", tex: "chest_front" },
  { id: "SLEEP", name: "Сон", cat: "move", tex: "bell" },
  { id: "PORTAL", name: "Порталы", cat: "move", tex: "obsidian" },
  { id: "BIOME", name: "Исследование биомов", cat: "move", tex: "compass" },
  { id: "RIDE", name: "Поездка", cat: "move", tex: "minecart" },
  { id: "GLIDE", name: "Полёт на элитрах", cat: "move", tex: "elytra" },
  { id: "JUKEBOX", name: "Проигрыватель", cat: "move", tex: "jukebox_top" }
];

const TYPE_CATEGORIES = [
  { id: "all", label: "Все 50" },
  { id: "craft", label: "Ремесло" },
  { id: "world", label: "Добыча и стройка" },
  { id: "combat", label: "Бой и мобы" },
  { id: "social", label: "Животные и торговля" },
  { id: "move", label: "Мир и движение" }
];

const HUD_SIMS = {
  bossbar: {
    icon: "baked_potato",
    level: 21,
    xp: 0.64,
    hearts: 10,
    bossbar: { text: "1-01 Съешь - печёный картофель | 32/50 (64%)", pct: 64 },
    actionbar: `<span class="ab-gold">Съешь - печёный картофель</span> <span class="ab-muted">|</span> <span class="ab-green">32</span>/50 <span class="ab-muted">(+1)</span>`,
    hotbar: ["baked_potato", "iron_pickaxe", "potion", null, null, null, null, "compass", "chest_front"],
    caption: "Закрепи квест ПКМ в меню или командой /quest track - боссбар покажет прогресс с троттлингом и автоскрытием."
  },
  actionbar: {
    icon: "deepslate_iron_ore",
    level: 24,
    xp: 0.42,
    hearts: 9,
    actionbar: `<span class="ab-gold">Добыча руды</span> <span class="ab-muted">|</span> <span class="ab-green">19</span>/40 <span class="ab-muted">(+1)</span>`,
    hotbar: ["iron_pickaxe", "deepslate_iron_ore", "coal", null, null, null, null, null, "cooked_beef"],
    caption: "Каждое зачтённое действие мягко обновляет строку над хотбаром. Руды, поставленные игроками, игнорируются."
  },
  complete: {
    icon: "diamond",
    level: 25,
    xp: 0.88,
    hearts: 10,
    title: { main: "Квест закрыт", sub: "Скрафти - факелы", gold: false },
    chat: "Квест закрыт: Скрафти - факелы (01-03)",
    actionbar: `<span class="ab-green">Награда выдана:</span> Алмаз x3, Редстоун x39`,
    hotbar: ["diamond", "redstone", "iron_pickaxe", null, null, null, null, "compass", "bread"],
    caption: "При закрытии квеста срабатывают Title, частицы, звук и моментальная выдача награды с защитой от повторов."
  },
  stage: {
    icon: "elytra",
    level: 32,
    xp: 0.96,
    hearts: 10,
    title: { main: "Этап 13 закрыт", sub: "Дальний Край", gold: true },
    chat: "Steve закрыл этап 13 - Дальний Край на 100%.",
    actionbar: `<span class="ab-gold">Открыт этап 14:</span> Гранд-Мастер SMP`,
    hotbar: ["elytra", "firework_rocket", "enchanted_book", "experience_bottle", null, null, null, null, "golden_carrot"],
    caption: "Бонус за 50/50 выдаётся один раз на сезон, а при желании объявление о закрытии этапа уходит в общий чат."
  },
  rewards: {
    icon: "chest_front",
    level: 17,
    xp: 0.51,
    hearts: 8,
    chat: "Часть наград ушла в очередь (3). Забери в /quest rewards",
    actionbar: `<span class="ab-gold">В очереди ждут награды:</span> <span class="ab-green">3</span>`,
    hotbar: ["iron_pickaxe", "bread", "coal", "stone_bricks", "netherrack", "iron_ingot", "wheat", "paper", "bone"],
    caption: "Если инвентарь забит, остаток безопасно сохраняется в SQLite/MySQL и забирается одним кликом без дюпа."
  },
  update: {
    icon: "experience_bottle",
    level: 30,
    xp: 0.72,
    hearts: 10,
    chat: "Доступна новая версия JQuests. Команда: /jq update apply",
    actionbar: `<span class="ab-echo">plugins/update/</span> <span class="ab-muted">·</span> <span class="ab-green">проверка SHA-256 пройдена</span>`,
    hotbar: ["command_block_front", "experience_bottle", "paper", null, null, null, null, null, "compass"],
    caption: "Админы получают уведомление при входе, а /jq update apply скачивает проверенный JAR в plugins/update/ до рестарта."
  }
};

const CONFIG_FIELDS = [
  { key: "require-active-quest", section: "progression", label: "Требовать выбранный квест", val: true },
  { key: "strict-sequential-quests", section: "progression", label: "Строгий порядок квестов", val: true },
  { key: "strict-sequential-stages", section: "progression", label: "Строгий порядок этапов (50/50)", val: true },
  { key: "respect-cancelled-events", section: "progression", label: "Учитывать приваты WorldGuard", val: true },
  { key: "enabled", section: "bossbar", label: "Показывать боссбар", val: true },
  { key: "auto-deliver-on-complete", section: "rewards", label: "Автовыдача наград в инвентарь", val: true },
  { key: "track-placed-blocks", section: "anti-abuse", label: "Блокировать фарм поставленных руд", val: true },
  { key: "persist-in-storage", section: "anti-abuse", label: "Хранить анти-абуз в БД", val: true },
  { key: "enabled", section: "updates", label: "Проверка обновлений GitHub", val: true },
  { key: "allow-command-download", section: "updates", label: "Разрешить /jq update apply", val: true }
];

const configState = CONFIG_FIELDS.map((f) => ({ ...f }));
let activeStage = 1;
let activeTypeCat = "all";

function formatRuDate(iso) {
  if (!iso) {
    return "";
  }
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) {
    return "";
  }
  return new Intl.DateTimeFormat("ru-RU", {
    day: "numeric",
    month: "short",
    year: "numeric"
  }).format(date).replace(/\s*г\.?$/, "");
}

function formatSize(bytes) {
  if (!bytes || bytes <= 0) {
    return "";
  }
  const kb = bytes / 1024;
  if (kb < 1024) {
    return `${Math.max(1, Math.round(kb))}\u00a0КБ`;
  }
  return `${(kb / 1024).toFixed(1).replace(".", ",")}\u00a0МБ`;
}

function readReleasesCache() {
  try {
    const raw = sessionStorage.getItem(CACHE_KEY);
    if (!raw) {
      return null;
    }
    const parsed = JSON.parse(raw);
    if (!parsed || Date.now() - parsed.ts > CACHE_TTL_MS || !Array.isArray(parsed.items)) {
      return null;
    }
    return parsed.items;
  } catch {
    return null;
  }
}

function writeReleasesCache(items) {
  try {
    sessionStorage.setItem(CACHE_KEY, JSON.stringify({ ts: Date.now(), items }));
  } catch {
    return;
  }
}

async function fetchReleases() {
  const cached = readReleasesCache();
  if (cached) {
    return cached;
  }
  const res = await fetch(RELEASES_API, {
    headers: { Accept: "application/vnd.github+json" }
  });
  if (!res.ok) {
    throw new Error(`HTTP ${res.status}`);
  }
  const data = await res.json();
  const items = Array.isArray(data) ? data.filter((r) => !r.draft) : [];
  writeReleasesCache(items);
  return items;
}

function pickJarAsset(release) {
  const assets = Array.isArray(release.assets) ? release.assets : [];
  const jars = assets.filter((a) => typeof a.name === "string" && a.name.toLowerCase().endsWith(".jar") && !a.name.includes("sources") && !a.name.includes("javadoc"));
  return jars[0] || null;
}

function updateLatestLinks(releases) {
  const stable = releases.find((r) => !r.prerelease && pickJarAsset(r)) || releases.find((r) => pickJarAsset(r));
  if (!stable) {
    return;
  }
  const asset = pickJarAsset(stable);
  if (!asset || !asset.browser_download_url) {
    return;
  }
  document.querySelectorAll(".js-dl-latest").forEach((link) => {
    link.href = asset.browser_download_url;
  });
}

function renderReleaseMenu(menuEl, releases, stateText) {
  menuEl.innerHTML = "";
  if (stateText) {
    const state = document.createElement("div");
    state.className = "dl-state";
    state.textContent = stateText;
    menuEl.appendChild(state);
  } else if (!releases.length) {
    const empty = document.createElement("div");
    empty.className = "dl-state";
    empty.textContent = "Пока нет опубликованных релизов.";
    menuEl.appendChild(empty);
  } else {
    const list = document.createElement("div");
    list.className = "dl-menu-list";
    releases.forEach((rel, idx) => {
      const asset = pickJarAsset(rel);
      const url = asset ? asset.browser_download_url : rel.html_url || RELEASES_PAGE;
      const row = document.createElement("div");
      row.className = "dl-item";

      const link = document.createElement("a");
      link.className = "dl-item-link";
      link.href = url;
      link.rel = "noopener";

      const top = document.createElement("div");
      top.className = "dl-item-top";

      const dot = document.createElement("span");
      dot.className = `dl-dot${rel.prerelease ? " is-pre" : ""}`;
      top.appendChild(dot);

      const tag = document.createElement("span");
      tag.className = "dl-tag";
      tag.textContent = rel.tag_name || rel.name || "Релиз";
      top.appendChild(tag);

      if (idx === 0 || rel.prerelease) {
        const badge = document.createElement("span");
        badge.className = `dl-badge${rel.prerelease ? " is-pre" : ""}`;
        badge.textContent = rel.prerelease ? "Тест" : "Последний";
        top.appendChild(badge);
      }

      const meta = document.createElement("div");
      meta.className = "dl-meta";
      const parts = [];
      const dt = formatRuDate(rel.published_at);
      if (dt) {
        parts.push(dt);
      }
      if (asset) {
        const sz = formatSize(asset.size);
        if (sz) {
          parts.push(sz);
        }
        const dl = asset.download_count || 0;
        parts.push(`${dl}\u00a0${pluralRu(dl, "загрузка", "загрузки", "загрузок")}`);
      }
      meta.textContent = parts.join(" · ");

      link.appendChild(top);
      link.appendChild(meta);
      row.appendChild(link);

      if (asset && asset.browser_download_url) {
        const copyBtn = document.createElement("button");
        copyBtn.type = "button";
        copyBtn.className = "dl-copy";
        copyBtn.title = "Скопировать ссылку на JAR";
        copyBtn.setAttribute("aria-label", "Скопировать ссылку на JAR");
        copyBtn.innerHTML = `<svg viewBox="0 0 16 16" width="13" height="13" fill="none" stroke="currentColor" stroke-width="1.8"><rect x="5" y="5" width="8" height="8"/><path d="M3 11V3h8"/></svg>`;
        copyBtn.addEventListener("click", (e) => {
          e.preventDefault();
          e.stopPropagation();
          navigator.clipboard?.writeText(asset.browser_download_url).then(() => {
            copyBtn.style.borderColor = "#7cd459";
            setTimeout(() => {
              copyBtn.style.borderColor = "";
            }, 900);
          });
        });
        row.appendChild(copyBtn);
      }
      list.appendChild(row);
    });
    menuEl.appendChild(list);
  }

  const foot = document.createElement("a");
  foot.className = "dl-foot";
  foot.href = RELEASES_PAGE;
  foot.target = "_blank";
  foot.rel = "noopener";
  foot.textContent = "Все релизы на GitHub →";
  menuEl.appendChild(foot);
}

function initDownloadWidgets() {
  const widgets = [...document.querySelectorAll("[data-dl-widget]")];
  let cachedList = null;

  const closeAll = () => {
    widgets.forEach((w) => {
      const btn = w.querySelector(".dl-caret");
      const menu = w.querySelector(".dl-menu");
      btn.setAttribute("aria-expanded", "false");
      menu.classList.remove("is-open");
      menu.setAttribute("aria-hidden", "true");
    });
  };

  widgets.forEach((w) => {
    const caret = w.querySelector(".dl-caret");
    const menu = w.querySelector(".dl-menu");
    renderReleaseMenu(menu, [], "…");

    caret.addEventListener("click", async (e) => {
      e.stopPropagation();
      const willOpen = !menu.classList.contains("is-open");
      closeAll();
      if (!willOpen) {
        return;
      }
      caret.setAttribute("aria-expanded", "true");
      menu.classList.add("is-open");
      menu.setAttribute("aria-hidden", "false");
      if (cachedList) {
        renderReleaseMenu(menu, cachedList, "");
        return;
      }
      renderReleaseMenu(menu, [], "Загрузка релизов…");
      try {
        cachedList = await fetchReleases();
        updateLatestLinks(cachedList);
        renderReleaseMenu(menu, cachedList, "");
      } catch {
        renderReleaseMenu(menu, [], "Не удалось загрузить список релизов.");
      }
    });
  });

  document.addEventListener("click", (e) => {
    if (!e.target.closest("[data-dl-widget]")) {
      closeAll();
    }
  });
  document.addEventListener("keydown", (e) => {
    if (e.key === "Escape") {
      closeAll();
    }
  });

  fetchReleases()
    .then((items) => {
      cachedList = items;
      updateLatestLinks(items);
    })
    .catch(() => {});
}

function initXpRail() {
  const fill = document.getElementById("xpFill");
  if (!fill) {
    return;
  }
  const update = () => {
    const max = Math.max(1, document.documentElement.scrollHeight - window.innerHeight);
    const ratio = Math.min(1, Math.max(0, window.scrollY / max));
    fill.style.transform = `scaleX(${ratio})`;
  };
  window.addEventListener("scroll", update, { passive: true });
  window.addEventListener("resize", update, { passive: true });
  update();
}

function positionTabIndicator(container) {
  if (!container) {
    return;
  }
  const indicator = container.querySelector(".tab-indicator");
  const active = container.querySelector(".is-active");
  if (!indicator || !active) {
    return;
  }
  const cRect = container.getBoundingClientRect();
  const aRect = active.getBoundingClientRect();
  const x = aRect.left - cRect.left;
  const y = aRect.bottom - cRect.top - 2;
  indicator.style.width = `${aRect.width}px`;
  indicator.style.transform = `translate3d(${x}px, ${y}px, 0)`;
}

function initHeroAtlas() {
  const grid = document.getElementById("heroAtlasGrid");
  const titleEl = document.getElementById("heroAtlasTitle");
  const descEl = document.getElementById("heroAtlasDesc");
  if (!grid) {
    return;
  }
  grid.innerHTML = "";
  STAGES.forEach((stage) => {
    const btn = document.createElement("button");
    btn.type = "button";
    btn.className = `atlas-slot${stage.n === activeStage ? " is-active" : ""}`;
    btn.setAttribute("aria-label", `Этап ${stage.n}: ${stage.title}`);
    btn.innerHTML = `<img class="pix" src="${TEX(stage.icon)}" alt="" width="26" height="26"><span class="slot-idx">${stage.n}</span>`;
    btn.addEventListener("mouseenter", () => {
      titleEl.textContent = `Этап ${stage.n}: ${stage.title}`;
      const bonusNames = stage.bonus.map((b) => b.name.toLowerCase()).join(", ");
      descEl.textContent = `${stage.count} заданий · бонус 100%: ${bonusNames}.`;
    });
    btn.addEventListener("click", () => {
      selectStage(stage.n, true);
      document.getElementById("workbench")?.scrollIntoView({ behavior: "smooth" });
    });
    grid.appendChild(btn);
  });
}

function initHudVitals() {
  const hearts = document.getElementById("simHearts");
  const hunger = document.getElementById("simHunger");
  if (!hearts || !hunger) {
    return;
  }
  hearts.innerHTML = Array.from({ length: 10 }, () => `<span class="px-heart"></span>`).join("");
  hunger.innerHTML = Array.from({ length: 10 }, () => `<span class="px-food"></span>`).join("");
}

function triggerSparks() {
  const wrap = document.getElementById("simIconWrap");
  const sparks = document.getElementById("simSparks");
  if (!wrap || !sparks) {
    return;
  }
  wrap.classList.remove("is-pop");
  void wrap.offsetWidth;
  wrap.classList.add("is-pop");
  setTimeout(() => wrap.classList.remove("is-pop"), 220);

  sparks.innerHTML = "";
  if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) {
    return;
  }
  for (let i = 0; i < 8; i++) {
    const el = document.createElement("span");
    el.className = "spark";
    const angle = (Math.PI * 2 * i) / 8;
    const dx = Math.cos(angle) * 38;
    const dy = Math.sin(angle) * 34;
    el.style.background = i % 2 === 0 ? "#e6b450" : "#7cd459";
    sparks.appendChild(el);
    el.animate(
      [
        { transform: "translate(-50%, -50%) scale(1)", opacity: 1 },
        { transform: `translate(calc(-50% + ${dx}px), calc(-50% + ${dy}px)) scale(0.3)`, opacity: 0 }
      ],
      { duration: 360, easing: "cubic-bezier(0.23, 1, 0.32, 1)", fill: "forwards" }
    );
  }
}

function renderHudSim(key, withBurst) {
  const sim = HUD_SIMS[key] || HUD_SIMS.bossbar;
  const tabs = document.getElementById("hudTabs");
  if (tabs) {
    tabs.querySelectorAll(".sim-tab").forEach((t) => {
      const on = t.dataset.sim === key;
      t.classList.toggle("is-active", on);
      t.setAttribute("aria-selected", String(on));
    });
    positionTabIndicator(tabs);
  }

  const bb = document.getElementById("simBossbar");
  if (sim.bossbar) {
    bb.hidden = false;
    document.getElementById("simBossbarLabel").textContent = sim.bossbar.text;
    document.getElementById("simBossbarFill").style.width = `${sim.bossbar.pct}%`;
  } else {
    bb.hidden = true;
  }

  const banner = document.getElementById("simTitleBanner");
  if (sim.title) {
    banner.hidden = false;
    banner.classList.toggle("is-gold", Boolean(sim.title.gold));
    document.getElementById("simTitleMain").textContent = sim.title.main;
    document.getElementById("simTitleSub").textContent = sim.title.sub;
  } else {
    banner.hidden = true;
  }

  const chat = document.getElementById("simChat");
  if (sim.chat) {
    chat.hidden = false;
    chat.textContent = sim.chat;
  } else {
    chat.hidden = true;
  }

  document.getElementById("simIcon").src = TEX(sim.icon);
  document.getElementById("simActionbar").innerHTML = sim.actionbar || "";
  document.getElementById("simLevel").textContent = String(sim.level);
  document.getElementById("simXpFill").style.width = `${Math.round(sim.xp * 100)}%`;
  document.getElementById("simCaption").textContent = sim.caption;

  document.querySelectorAll("#simHearts .px-heart").forEach((h, idx) => {
    h.classList.toggle("is-empty", idx >= sim.hearts);
  });

  const hotbar = document.getElementById("simHotbar");
  hotbar.innerHTML = sim.hotbar.map((tex, idx) => {
    const img = tex ? `<img class="pix" src="${TEX(tex)}" alt="" width="24" height="24">` : "";
    return `<div class="hb-slot${idx === 0 ? " is-sel" : ""}">${img}</div>`;
  }).join("");

  if (withBurst) {
    triggerSparks();
  }
}

function initHudSim() {
  initHudVitals();
  const tabs = document.getElementById("hudTabs");
  if (tabs) {
    tabs.querySelectorAll(".sim-tab").forEach((btn) => {
      btn.addEventListener("click", () => renderHudSim(btn.dataset.sim, true));
    });
  }
  document.getElementById("simReplayBtn")?.addEventListener("click", () => triggerSparks());
  document.getElementById("simIconWrap")?.addEventListener("click", () => triggerSparks());
  renderHudSim("bossbar", false);
}

function renderStageInspector(stage) {
  document.getElementById("inspIcon").src = TEX(stage.icon);
  document.getElementById("inspKicker").textContent = `Этап ${stage.n} из ${STAGES.length}`;
  document.getElementById("inspTitle").textContent = stage.title;

  document.getElementById("inspMeta").innerHTML = `
    <span class="insp-pill">${stage.count}\u00a0заданий</span>
    <span class="insp-pill">Порог открытия: ${stage.req}\u00a0/\u00a0${stage.count}</span>
    <span class="insp-pill">Файл: quests_${stage.n}.yml</span>
  `;

  const bonusEl = document.getElementById("inspBonus");
  bonusEl.innerHTML = stage.bonus.map((b) => `
    <span class="reward-chip" tabindex="0" data-item="${b.name}">
      <img class="pix" src="${TEX(b.tex)}" alt="" width="20" height="20" loading="lazy">
      <span>x${b.amount}</span>
    </span>
  `).join("");

  const questsEl = document.getElementById("inspQuests");
  questsEl.innerHTML = stage.samples.map((q) => `
    <div class="quest-row">
      <div class="quest-row-icon" tabindex="0" data-item="${TEX_NAMES[q.tex] || q.title}">
        <img class="pix" src="${TEX(q.tex)}" alt="" width="20" height="20" loading="lazy">
      </div>
      <div class="quest-row-body">
        <strong>${q.title}</strong>
        <span>${q.id} · ${q.type} · цель: ${q.target}</span>
      </div>
    </div>
  `).join("");
}

function renderStageSlots(query) {
  const wrap = document.getElementById("wbSlots");
  const countEl = document.getElementById("wbCount");
  const emptyEl = document.getElementById("wbEmpty");
  if (!wrap) {
    return;
  }
  const q = (query || "").trim().toLowerCase();
  const filtered = q
    ? STAGES.filter((s) =>
      s.title.toLowerCase().includes(q)
      || String(s.n) === q
      || s.samples.some((x) => x.title.toLowerCase().includes(q) || x.type.toLowerCase().includes(q))
    )
    : STAGES;

  countEl.textContent = `${filtered.length} / ${STAGES.length}`;
  emptyEl.hidden = filtered.length > 0;
  wrap.innerHTML = "";
  filtered.forEach((stage) => {
    const btn = document.createElement("button");
    btn.type = "button";
    btn.className = `wb-slot${stage.n === activeStage ? " is-active" : ""}`;
    btn.setAttribute("role", "option");
    btn.setAttribute("aria-selected", String(stage.n === activeStage));
    btn.dataset.stage = String(stage.n);
    btn.dataset.item = `Этап ${stage.n}: ${stage.title}`;
    btn.innerHTML = `<img class="pix" src="${TEX(stage.icon)}" alt="" width="28" height="28" loading="lazy"><span class="slot-idx">${stage.n}</span>`;
    btn.addEventListener("click", () => selectStage(stage.n, true));
    wrap.appendChild(btn);
  });
}

function selectStage(num, syncUrl) {
  const stage = STAGES.find((s) => s.n === num) || STAGES[0];
  activeStage = stage.n;
  renderStageInspector(stage);
  document.querySelectorAll(".wb-slot").forEach((el) => {
    const on = Number(el.dataset.stage) === activeStage;
    el.classList.toggle("is-active", on);
    el.setAttribute("aria-selected", String(on));
  });
  document.querySelectorAll(".atlas-slot").forEach((el, idx) => {
    el.classList.toggle("is-active", idx + 1 === activeStage);
  });
  const titleEl = document.getElementById("heroAtlasTitle");
  const descEl = document.getElementById("heroAtlasDesc");
  if (titleEl && descEl) {
    titleEl.textContent = `Этап ${stage.n}: ${stage.title}`;
    const bonusNames = stage.bonus.map((b) => b.name.toLowerCase()).join(", ");
    descEl.textContent = `${stage.count} заданий · бонус 100%: ${bonusNames}.`;
  }
  if (syncUrl) {
    const url = new URL(window.location.href);
    url.searchParams.set("stage", String(activeStage));
    window.history.replaceState({}, "", url);
  }
}

function initWorkbench() {
  const search = document.getElementById("stageSearch");
  const initialParam = Number(new URLSearchParams(window.location.search).get("stage"));
  if (initialParam >= 1 && initialParam <= STAGES.length) {
    activeStage = initialParam;
  }
  renderStageSlots("");
  selectStage(activeStage, false);

  search?.addEventListener("input", () => renderStageSlots(search.value));
  document.addEventListener("keydown", (e) => {
    if (e.key === "/" && document.activeElement?.tagName !== "INPUT") {
      e.preventDefault();
      search?.focus();
    } else if (e.key === "Escape" && document.activeElement === search) {
      search.value = "";
      renderStageSlots("");
      search.blur();
    } else if (document.activeElement?.classList.contains("wb-slot")) {
      if (e.key === "ArrowRight") {
        e.preventDefault();
        const next = activeStage >= STAGES.length ? 1 : activeStage + 1;
        selectStage(next, true);
        document.querySelector(`.wb-slot[data-stage="${next}"]`)?.focus();
      } else if (e.key === "ArrowLeft") {
        e.preventDefault();
        const prev = activeStage <= 1 ? STAGES.length : activeStage - 1;
        selectStage(prev, true);
        document.querySelector(`.wb-slot[data-stage="${prev}"]`)?.focus();
      }
    }
  });
}

function renderTypes() {
  const grid = document.getElementById("typesGrid");
  const empty = document.getElementById("typesEmpty");
  const q = (document.getElementById("typeSearch")?.value || "").trim().toLowerCase();
  if (!grid) {
    return;
  }
  const filtered = QUEST_TYPES.filter((t) => {
    const catOk = activeTypeCat === "all" || t.cat === activeTypeCat;
    const textOk = !q || t.name.toLowerCase().includes(q) || t.id.toLowerCase().includes(q);
    return catOk && textOk;
  });
  empty.hidden = filtered.length > 0;
  grid.innerHTML = filtered.map((t) => `
    <div class="type-card">
      <div class="type-card-icon">
        <img class="pix" src="${TEX(t.tex)}" alt="" width="22" height="22" loading="lazy">
      </div>
      <div>
        <strong>${t.name}</strong>
        <span>${t.id}</span>
      </div>
    </div>
  `).join("");
}

function initTypes() {
  const bar = document.getElementById("typeFilters");
  if (!bar) {
    return;
  }
  bar.innerHTML = TYPE_CATEGORIES.map((c) =>
    `<button type="button" class="filter-chip${c.id === activeTypeCat ? " is-active" : ""}" data-cat="${c.id}">${c.label}</button>`
  ).join("");
  bar.querySelectorAll(".filter-chip").forEach((btn) => {
    btn.addEventListener("click", () => {
      activeTypeCat = btn.dataset.cat;
      bar.querySelectorAll(".filter-chip").forEach((b) => b.classList.toggle("is-active", b === btn));
      renderTypes();
    });
  });
  document.getElementById("typeSearch")?.addEventListener("input", renderTypes);
  renderTypes();
}

function switchConsoleTab(tabKey) {
  const tabs = document.getElementById("consoleTabs");
  if (tabs) {
    tabs.querySelectorAll(".console-tab").forEach((btn) => {
      const on = btn.dataset.tab === tabKey;
      btn.classList.toggle("is-active", on);
      btn.setAttribute("aria-selected", String(on));
    });
    positionTabIndicator(tabs);
  }
  document.querySelectorAll(".console-pane").forEach((pane) => {
    const on = pane.id === `pane-${tabKey}`;
    pane.hidden = !on;
    pane.classList.toggle("is-active", on);
  });
}

function buildYamlText() {
  const sections = ["progression", "bossbar", "rewards", "anti-abuse", "updates"];
  const lines = [];
  sections.forEach((sec) => {
    lines.push(`${sec}:`);
    configState.filter((f) => f.section === sec).forEach((f) => {
      lines.push(`  ${f.key}: ${f.val}`);
    });
  });
  return lines.join("\n");
}

function renderConfigBuilder() {
  const wrap = document.getElementById("cfgToggles");
  const pre = document.getElementById("cfgYaml");
  const countEl = document.getElementById("cfgCount");
  if (!wrap || !pre) {
    return;
  }
  const enabledCount = configState.filter((f) => f.val).length;
  countEl.textContent = `${enabledCount} / ${configState.length}`;
  wrap.innerHTML = "";
  configState.forEach((field, idx) => {
    const btn = document.createElement("button");
    btn.type = "button";
    btn.className = `cfg-toggle${field.val ? " is-on" : ""}`;
    btn.innerHTML = `
      <div>
        <strong>${field.label}</strong>
        <span>${field.section}.${field.key}</span>
      </div>
      <span class="cfg-pill">${field.val ? "вкл" : "выкл"}</span>
    `;
    btn.addEventListener("click", () => {
      configState[idx].val = !configState[idx].val;
      renderConfigBuilder();
    });
    wrap.appendChild(btn);
  });

  const sections = ["progression", "bossbar", "rewards", "anti-abuse", "updates"];
  const html = [];
  sections.forEach((sec) => {
    html.push(`<span class="yk">${sec}:</span>`);
    configState.filter((f) => f.section === sec).forEach((f) => {
      const cls = f.val ? "yb" : "yf";
      html.push(`  <span class="yk">${f.key}:</span> <span class="${cls}">${f.val}</span>`);
    });
  });
  pre.innerHTML = html.join("\n");
}

function initConsole() {
  const tabs = document.getElementById("consoleTabs");
  if (tabs) {
    tabs.querySelectorAll(".console-tab").forEach((btn) => {
      btn.addEventListener("click", () => switchConsoleTab(btn.dataset.tab));
    });
  }
  renderConfigBuilder();
  switchConsoleTab("commands");

  const copyBtn = document.getElementById("cfgCopyBtn");
  copyBtn?.addEventListener("click", () => {
    navigator.clipboard?.writeText(buildYamlText()).then(() => {
      copyBtn.textContent = "Скопировано";
      setTimeout(() => {
        copyBtn.textContent = "Скопировать";
      }, 1100);
    });
  });

  document.querySelectorAll("[data-jump-tab]").forEach((el) => {
    el.addEventListener("click", () => {
      switchConsoleTab(el.dataset.jumpTab);
      document.getElementById("commands")?.scrollIntoView({ behavior: "smooth" });
    });
  });
  document.querySelectorAll("[data-jump-sim]").forEach((el) => {
    el.addEventListener("click", () => {
      renderHudSim(el.dataset.jumpSim, true);
      document.getElementById("hud-sim")?.scrollIntoView({ behavior: "smooth" });
    });
  });
}

function initTooltips() {
  const tip = document.getElementById("itemTooltip");
  if (!tip) {
    return;
  }
  const show = (target, x, y) => {
    const label = target.getAttribute("data-item");
    if (!label) {
      return;
    }
    tip.textContent = label;
    tip.hidden = false;
    const rect = tip.getBoundingClientRect();
    const left = Math.min(window.innerWidth - rect.width - 10, Math.max(10, x + 14));
    const top = Math.max(10, y - rect.height - 10);
    tip.style.left = `${left}px`;
    tip.style.top = `${top}px`;
  };
  const hide = () => {
    tip.hidden = true;
  };
  document.addEventListener("pointermove", (e) => {
    const target = e.target.closest("[data-item]");
    if (target) {
      show(target, e.clientX, e.clientY);
    } else {
      hide();
    }
  });
  document.addEventListener("focusin", (e) => {
    const target = e.target.closest("[data-item]");
    if (target) {
      const r = target.getBoundingClientRect();
      show(target, r.left + r.width / 2, r.top);
    }
  });
  document.addEventListener("focusout", hide);
}

window.addEventListener("resize", () => {
  positionTabIndicator(document.getElementById("hudTabs"));
  positionTabIndicator(document.getElementById("consoleTabs"));
}, { passive: true });

document.addEventListener("DOMContentLoaded", () => {
  initDownloadWidgets();
  initXpRail();
  initHeroAtlas();
  initHudSim();
  initWorkbench();
  initTypes();
  initConsole();
  initTooltips();
  requestAnimationFrame(() => {
    positionTabIndicator(document.getElementById("hudTabs"));
    positionTabIndicator(document.getElementById("consoleTabs"));
  });
});
