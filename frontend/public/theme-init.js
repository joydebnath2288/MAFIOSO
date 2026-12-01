(function () {
  try {
    var t = localStorage.getItem('mafioso_theme');
    var valid = [
      'classic',
      'one-dark',
      'catppuccin',
      'rose-pine',
      'solarized',
      'dracula',
      'tokyo-night',
      'strawberry-daiquiri',
      'synthwave-84',
      'emerald-forest'
    ];
    if (t && valid.indexOf(t) !== -1) {
      document.documentElement.dataset.theme = t;
      document.documentElement.style.colorScheme = t === 'classic' ? 'light' : 'dark';
    }
  } catch (e) {}
})();
