window.NAMA_TUTORIAL_CONFIG = {
  appId: 'namapick',
  assetBase: 'https://nama1223.github.io/NamaPick/tutorial/img/',
  buttonImage: 'https://nama1223.github.io/NamaPick/tutorial/img/tutorial-button.png',
  bridge: 'NamaPickTutorialBridge',
  introTitle: 'NamaPickの使い方',
  introText: '写真と動画の仕分けを案内するナマ。章ごとに分かれているので、気になるところだけ見てもいいナマ',
  chapters: [
    {
      id: 'basics', title: '基本の画面', desc: 'タブと「最新」の見方ナマ', icon: 'wave', since: 1, page: 'recent',
      steps: [
        { text: 'NamaPickの使い方を案内するナマ。初めての人はこの章から見るといいナマ。途中でやめたい時は✕、見直しは{{btnPos}}のボタンからいつでもできるナマ', pose: 'wave' },
        { target: '#tabs', text: '下のタブで画面を切り替えるナマ。最新・フォルダ・整頓・設定の4つナマ', pose: 'point' },
        { target: '#tabs button[data-t="dir"]', text: '「フォルダ」は端末のフォルダ一覧ナマ。並び替えもここでできるナマ', pose: 'point' },
        { target: '.grid', bubblePos: 'top', text: '「最新」には新しい順に写真と動画が並ぶナマ。動画には再生時間のバッジが付くナマ', pose: 'point' },
        { target: '#hs', text: '右上の🔍はファイル名の検索ナマ。「.jpg」のように拡張子でも探せるナマ', pose: 'point' },
        { target: '#hb', text: '「整頓」ボタンは、最新の写真をそのまま仕分け始められる入口ナマ', pose: 'point' }
      ]
    },
    {
      id: 'sorting', title: '整頓のしかた', desc: 'スワイプとボタンで仕分けるナマ', icon: 'sparkle', since: 1, page: 'sort',
      steps: [
        { target: '#body .row:last-child', text: '整頓はフォルダを選ぶところから始まるナマ', pose: 'point' },
        { target: '#body .row:last-child', mode: 'tap', text: 'この行をタップすると整頓画面が開くナマ。試しにやってみるナマ（この時点では写真は移動しないナマ）', pose: 'point' },
        { target: '.car', bubblePos: 'top', text: '真ん中の写真が今の仕分け対象ナマ。左右にスワイプすると前後の写真に移るナマ', pose: 'point' },
        { target: '.dst', bubblePos: 'top', text: '下のボタンが仕分け先ナマ。押すと写真がそのフォルダへ移動するナマ', pose: 'point' },
        { target: '.car', bubblePos: 'top', text: '上下スワイプでも仕分けできるナマ。行き先は設定で変えられるナマ（初期は下がゴミ箱ナマ）', pose: 'point' },
        { target: '.hd .un', text: '間違えたら「戻す」で1つ前に戻れるナマ', pose: 'point' }
      ]
    },
    {
      id: 'viewer', title: 'ビューアと動画', desc: '大きく見る・動画を操るナマ', icon: 'yay', since: 1, page: 'recent',
      steps: [
        { target: '.grid .cell', mode: 'tap', text: '写真や動画をタップすると大きく開くナマ。1枚タップしてみるナマ（動画を開くと、この章の説明が全部出るナマ）', pose: 'point' },
        { target: '.car', mode: 'free', bubblePos: 'top', text: '左右スワイプで前後のファイルへ移るナマ。画面の端からスワイプし始めても同じナマ。このステップの間は実際にスワイプして試せるナマ', pose: 'point' },
        { target: '.bb', text: '下のバーからは情報・編集・QR・印刷が開けるナマ。動画では使えない物もあるナマ', pose: 'point' },
        { target: '.hd [data-a="del"]', text: '削除は2回押しナマ。1回目で確認が出て、制限時間内にもう1回押すとゴミ箱へ行くナマ', pose: 'point' },
        { text: 'ここからは動画の話ナマ。写真を開いていると、この先の動画の説明は自動で飛ばされるナマ', pose: 'thinking' },
        { target: '.vui', bubblePos: 'top', text: '動画の操作はここナマ。«10秒と10秒»はタップで10秒、長押しで30秒。«30秒と30秒»のボタンもあるナマ', pose: 'point' },
        { target: '.sl[data-k="0"] video', mode: 'free', bubblePos: 'top', text: '動画の絵の上で左右にドラッグすると、再生位置を動かせる（シーク）ナマ。絵の外側のスワイプはファイル移動ナマ。このステップの間は実際に試せるナマ', pose: 'point' },
        { target: '.vui [data-v="fs"]', bubblePos: 'top', text: '⛶で全画面ナマ。横長の動画は自動回転がオフでも横向きに固定されるナマ', pose: 'point' }
      ]
    },
    {
      id: 'search', title: '検索と並び替え', desc: '名前・拡張子で探すナマ', icon: 'question', since: 1, page: 'search',
      steps: [
        { target: '.q', mode: 'free', text: 'ファイル名の一部で検索できるナマ。試しに「.jpg」と入れて検索してみるナマ。結果が出てから「つぎへ」に進むといいナマ', pose: 'point' },
        { target: '.srt', mode: 'free', text: '結果は日時順・名前順・サイズ順に並び替えられるナマ。右のボタンで昇順と降順を切り替えるナマ。実際に切り替えて試せるナマ', pose: 'point' },
        { text: 'フォルダ名に一致したフォルダも一緒に表示されるナマ。大きなフォルダの中身を探す時に便利ナマ', pose: 'thinking' }
      ]
    },
    {
      id: 'settings', title: '設定', desc: '仕分け先やテーマを変えるナマ', icon: 'thinking', since: 1, page: 'set',
      steps: [
        { target: '[data-st="sort"]', mode: 'tap', text: '設定は「仕分け」と「その他」の2タブ構成ナマ。まず「仕分け」をタップして開くナマ（もう開いている時はそのままでいいナマ）', pose: 'point' },
        { target: '[data-n="0"]', text: '仕分け先の名前はここで変えるナマ。「変更」からフォルダも選び直せるナマ', pose: 'point' },
        { target: '[data-swu]', text: '整頓中の上スワイプ・下スワイプの行き先もここナマ', pose: 'point' },
        { target: '[data-st="other"]', mode: 'tap', text: '「その他」タブにはテーマカラーやゴミ箱、更新の確認があるナマ。タップして切り替えてみるナマ', pose: 'point' },
        { target: '[data-tr]', bubblePos: 'top', text: 'ゴミ箱を空にするのはここナマ。件数も出るナマ', pose: 'point' },
        { target: '[data-chk]', bubblePos: 'top', text: 'アプリの更新は自動で確認されるナマ。手動で確かめたい時はこのボタンでもできるナマ', pose: 'point' }
      ]
    }
  ],
  en: {
    introTitle: 'How to use NamaPick',
    introText: 'I will show you how to sort photos and videos, nama. The guide is split into chapters, so you can read only the parts you care about, nama',
    chapters: [
      {
        id: 'basics', title: 'The Basics', desc: 'Tabs and the Latest view, nama', icon: 'wave', since: 1, page: 'recent',
        steps: [
          { text: 'I will show you how to use NamaPick, nama. Start with this chapter if you are new, nama. You can quit anytime with the ✕, and reopen it from the button at {{btnPos}}, nama', pose: 'wave' },
          { target: '#tabs', text: 'Switch screens with the tabs at the bottom: Latest, Folders, Sort, and Settings, nama', pose: 'point' },
          { target: '#tabs button[data-t="dir"]', text: 'Folders lists the folders on your device, and you can sort them here, nama', pose: 'point' },
          { target: '.grid', bubblePos: 'top', text: 'Latest shows photos and videos, newest first, nama. Videos carry a badge with their length, nama', pose: 'point' },
          { target: '#hs', text: 'The 🔍 at the top right searches by file name, nama. You can also search by extension, like ".jpg", nama', pose: 'point' },
          { target: '#hb', text: 'The Sort button starts sorting straight from your latest photos, nama', pose: 'point' }
        ]
      },
      {
        id: 'sorting', title: 'Sorting', desc: 'Sort with swipes and buttons, nama', icon: 'sparkle', since: 1, page: 'sort',
        steps: [
          { target: '#body .row:last-child', text: 'Sorting starts by picking a folder, nama', pose: 'point' },
          { target: '#body .row:last-child', mode: 'tap', text: 'Tap a row to open the sorting screen, nama. Give it a try (nothing moves yet), nama', pose: 'point' },
          { target: '.car', bubblePos: 'top', text: 'The photo in the center is the one being sorted, nama. Swipe sideways to move to the next or previous photo, nama', pose: 'point' },
          { target: '.dst', bubblePos: 'top', text: 'The buttons at the bottom are the destinations, nama. Tapping one moves the photo to that folder, nama', pose: 'point' },
          { target: '.car', bubblePos: 'top', text: 'You can also sort with up and down swipes, nama. The destinations can be changed in Settings (down is the trash by default), nama', pose: 'point' },
          { target: '.hd .un', text: 'Made a mistake? The undo button takes you one step back, nama', pose: 'point' }
        ]
      },
      {
        id: 'viewer', title: 'Viewer & Videos', desc: 'View big, control videos, nama', icon: 'yay', since: 1, page: 'recent',
        steps: [
          { target: '.grid .cell', mode: 'tap', text: 'Tap a photo or video to open it big, nama. Try tapping one (opening a video shows every step in this chapter), nama', pose: 'point' },
          { target: '.car', mode: 'free', bubblePos: 'top', text: 'Swipe sideways to move between files, nama. Starting the swipe from the very edge works too, and you can actually try swiping during this step, nama', pose: 'point' },
          { target: '.bb', text: 'The bottom bar opens Info, Edit, QR, and Print, nama. Some of them are unavailable for videos, nama', pose: 'point' },
          { target: '.hd [data-a="del"]', text: 'Delete needs two presses, nama. The first press arms it, and a second press within the time limit sends the file to the trash, nama', pose: 'point' },
          { text: 'The next part is about videos, nama. If you opened a photo, the video steps after this are skipped automatically, nama', pose: 'thinking' },
          { target: '.vui', bubblePos: 'top', text: 'Video controls live here, nama. The 10-second buttons move 10 seconds on a tap and 30 seconds on a long press, and there are dedicated 30-second buttons too, nama', pose: 'point' },
          { target: '.sl[data-k="0"] video', mode: 'free', bubblePos: 'top', text: 'Drag sideways on the video picture itself to seek, nama. Swiping outside the picture moves between files, and you can actually try it during this step, nama', pose: 'point' },
          { target: '.vui [data-v="fs"]', bubblePos: 'top', text: 'The ⛶ button goes fullscreen, nama. A wide video locks to landscape even when auto-rotate is off, nama', pose: 'point' }
        ]
      },
      {
        id: 'search', title: 'Search & Sorting', desc: 'Find by name or extension, nama', icon: 'question', since: 1, page: 'search',
        steps: [
          { target: '.q', mode: 'free', text: 'Search by part of a file name, nama. Try typing ".jpg" and running the search, nama. Move on with Next once the results are out, nama', pose: 'point' },
          { target: '.srt', mode: 'free', text: 'Results can be sorted by date, name, or size, nama. The button on the right flips ascending and descending, and you can actually try switching them here, nama', pose: 'point' },
          { text: 'Folders whose names match are shown too, nama. Handy when digging into a big folder, nama', pose: 'thinking' }
        ]
      },
      {
        id: 'settings', title: 'Settings', desc: 'Destinations and themes, nama', icon: 'thinking', since: 1, page: 'set',
        steps: [
          { target: '[data-st="sort"]', mode: 'tap', text: 'Settings has two tabs, Sort and Other, nama. Tap Sort to open it first (if it is already open, just move on), nama', pose: 'point' },
          { target: '[data-n="0"]', text: 'Rename sorting destinations here, nama. The Change button lets you pick a different folder, nama', pose: 'point' },
          { target: '[data-swu]', text: 'The destinations for up and down swipes during sorting are here too, nama', pose: 'point' },
          { target: '[data-st="other"]', mode: 'tap', text: 'The Other tab holds theme colors, the trash, and update checks, nama. Tap to switch over, nama', pose: 'point' },
          { target: '[data-tr]', bubblePos: 'top', text: 'Empty the trash here, nama. It also shows how many items are inside, nama', pose: 'point' },
          { target: '[data-chk]', bubblePos: 'top', text: 'The app checks for updates automatically, nama. Use this button to check right now, nama', pose: 'point' }
        ]
      }
    ]
  }
};
