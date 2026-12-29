using System.Diagnostics;
using System.Drawing;
using System.Runtime.InteropServices;
using System.Windows.Forms;

namespace BounzeDesktop;

internal static class Program
{
    [STAThread]
    static void Main()
    {
        ApplicationConfiguration.Initialize();
        Application.Run(new BounzeMainForm());
    }
}

internal sealed class BounzeMainForm : Form
{
    [DllImport("winmm.dll", CharSet = CharSet.Unicode)]
    private static extern int mciSendString(string command, System.Text.StringBuilder? buffer, int bufferSize, IntPtr hwndCallback);

    private readonly ListBox _trackList = new();
    private readonly Label _titleLabel = new();
    private readonly Label _statusLabel = new();
    private readonly Button _playBtn = new();
    private readonly TrackBar _volBar = new();
    private readonly List<string> _files = new();
    private int _currentIdx = -1;
    private bool _isPlaying = false;

    public BounzeMainForm()
    {
        Text = "BOUNZE! Desktop v1.3.0";
        Size = new Size(920, 600);
        MinimumSize = new Size(740, 480);
        BackColor = Color.FromArgb(14, 17, 26);
        ForeColor = Color.FromArgb(248, 250, 252);
        StartPosition = FormStartPosition.CenterScreen;

        var header = new Panel
        {
            Dock = DockStyle.Top,
            Height = 68,
            BackColor = Color.FromArgb(22, 27, 41),
            Padding = new Padding(18, 12, 18, 12)
        };

        var brand = new Label
        {
            Text = "BOUNZE!  ·  DESKTOP AUDIO STUDIO",
            Font = new Font("Segoe UI", 14f, FontStyle.Bold),
            ForeColor = Color.FromArgb(56, 189, 248),
            AutoSize = true,
            Location = new Point(18, 18)
        };

        var openFolderBtn = MakeButton("Add Folder", Color.FromArgb(56, 189, 248), Color.FromArgb(11, 16, 27));
        openFolderBtn.Location = new Point(540, 16);
        openFolderBtn.Anchor = AnchorStyles.Top | AnchorStyles.Right;
        openFolderBtn.Click += (_, _) => PickFolder();

        var openWebBtn = MakeButton("Open Web Hub", Color.FromArgb(36, 43, 64), Color.White);
        openWebBtn.Location = new Point(665, 16);
        openWebBtn.Anchor = AnchorStyles.Top | AnchorStyles.Right;
        openWebBtn.Click += (_, _) => OpenUrl("https://minjeuuu.github.io/BOUNZE/");

        var githubBtn = MakeButton("Releases", Color.FromArgb(36, 43, 64), Color.White);
        githubBtn.Location = new Point(795, 16);
        githubBtn.Anchor = AnchorStyles.Top | AnchorStyles.Right;
        githubBtn.Click += (_, _) => OpenUrl("https://github.com/minjeuuu/BOUNZE/releases");

        header.Controls.AddRange(new Control[] { brand, openFolderBtn, openWebBtn, githubBtn });

        _trackList.Dock = DockStyle.Fill;
        _trackList.BackColor = Color.FromArgb(14, 17, 26);
        _trackList.ForeColor = Color.FromArgb(226, 232, 240);
        _trackList.BorderStyle = BorderStyle.None;
        _trackList.Font = new Font("Segoe UI", 10.5f);
        _trackList.ItemHeight = 28;
        _trackList.DoubleClick += (_, _) =>
        {
            if (_trackList.SelectedIndex >= 0) PlayIndex(_trackList.SelectedIndex);
        };

        var transport = new Panel
        {
            Dock = DockStyle.Bottom,
            Height = 112,
            BackColor = Color.FromArgb(22, 27, 41),
            Padding = new Padding(18, 12, 18, 12)
        };

        _titleLabel.Text = "Ready — click Add Folder to load local MP3 / WAV / WMA tracks";
        _titleLabel.Font = new Font("Segoe UI", 11.5f, FontStyle.Bold);
        _titleLabel.ForeColor = Color.White;
        _titleLabel.Location = new Point(18, 12);
        _titleLabel.Size = new Size(860, 24);

        _statusLabel.Text = "Made by Matthew Corpuz  ·  BOUNZE! v1.3.0";
        _statusLabel.Font = new Font("Segoe UI", 9f);
        _statusLabel.ForeColor = Color.FromArgb(148, 163, 184);
        _statusLabel.Location = new Point(18, 38);
        _statusLabel.Size = new Size(520, 20);

        var prevBtn = MakeButton("Prev", Color.FromArgb(36, 43, 64), Color.White);
        prevBtn.Size = new Size(76, 34);
        prevBtn.Location = new Point(18, 66);
        prevBtn.Click += (_, _) => { if (_files.Count > 0) PlayIndex((_currentIdx - 1 + _files.Count) % _files.Count); };

        _playBtn.Text = "Play";
        _playBtn.FlatStyle = FlatStyle.Flat;
        _playBtn.FlatAppearance.BorderSize = 0;
        _playBtn.BackColor = Color.FromArgb(56, 189, 248);
        _playBtn.ForeColor = Color.FromArgb(11, 16, 27);
        _playBtn.Font = new Font("Segoe UI", 9.5f, FontStyle.Bold);
        _playBtn.Size = new Size(92, 34);
        _playBtn.Location = new Point(104, 66);
        _playBtn.Click += (_, _) => TogglePlay();

        var nextBtn = MakeButton("Next", Color.FromArgb(36, 43, 64), Color.White);
        nextBtn.Size = new Size(76, 34);
        nextBtn.Location = new Point(206, 66);
        nextBtn.Click += (_, _) => { if (_files.Count > 0) PlayIndex((_currentIdx + 1) % _files.Count); };

        var stopBtn = MakeButton("Stop", Color.FromArgb(36, 43, 64), Color.White);
        stopBtn.Size = new Size(76, 34);
        stopBtn.Location = new Point(292, 66);
        stopBtn.Click += (_, _) => StopAudio();

        _volBar.Minimum = 0;
        _volBar.Maximum = 1000;
        _volBar.Value = 850;
        _volBar.TickStyle = TickStyle.None;
        _volBar.Location = new Point(660, 68);
        _volBar.Size = new Size(210, 30);
        _volBar.Anchor = AnchorStyles.Bottom | AnchorStyles.Right;
        _volBar.Scroll += (_, _) => mciSendString($"setaudio bounze volume to {_volBar.Value}", null, 0, IntPtr.Zero);

        transport.Controls.AddRange(new Control[] { _titleLabel, _statusLabel, prevBtn, _playBtn, nextBtn, stopBtn, _volBar });

        Controls.Add(_trackList);
        Controls.Add(header);
        Controls.Add(transport);

        FormClosing += (_, _) => StopAudio();
        LoadDefaultMusicFolder();
    }

    private static Button MakeButton(string text, Color bg, Color fg) => new()
    {
        Text = text,
        FlatStyle = FlatStyle.Flat,
        FlatAppearance = { BorderSize = 0 },
        BackColor = bg,
        ForeColor = fg,
        Font = new Font("Segoe UI", 9.5f, FontStyle.Bold),
        Size = new Size(116, 34),
        Cursor = Cursors.Hand
    };

    private void LoadDefaultMusicFolder()
    {
        var music = Environment.GetFolderPath(Environment.SpecialFolder.MyMusic);
        if (Directory.Exists(music)) ScanFolder(music);
    }

    private void PickFolder()
    {
        using var dlg = new FolderBrowserDialog { Description = "Select Music Folder" };
        if (dlg.ShowDialog() == DialogResult.OK) ScanFolder(dlg.SelectedPath);
    }

    private void ScanFolder(string dir)
    {
        var exts = new HashSet<string>(StringComparer.OrdinalIgnoreCase) { ".mp3", ".wav", ".wma", ".mid" };
        try
        {
            var found = Directory.EnumerateFiles(dir, "*.*", SearchOption.AllDirectories)
                .Where(f => exts.Contains(Path.GetExtension(f)))
                .Take(500)
                .ToList();
            _files.Clear();
            _files.AddRange(found);
            _trackList.Items.Clear();
            foreach (var f in _files) _trackList.Items.Add(Path.GetFileNameWithoutExtension(f));
            _statusLabel.Text = $"{_files.Count} audio tracks loaded from {dir}";
        }
        catch (Exception ex)
        {
            _statusLabel.Text = $"Scan warning: {ex.Message}";
        }
    }

    private void PlayIndex(int idx)
    {
        if (idx < 0 || idx >= _files.Count) return;
        StopAudio();
        _currentIdx = idx;
        var path = _files[idx];
        mciSendString($"open \"{path}\" alias bounze", null, 0, IntPtr.Zero);
        mciSendString($"setaudio bounze volume to {_volBar.Value}", null, 0, IntPtr.Zero);
        mciSendString("play bounze", null, 0, IntPtr.Zero);
        _isPlaying = true;
        _playBtn.Text = "Pause";
        _titleLabel.Text = Path.GetFileNameWithoutExtension(path);
        _statusLabel.Text = $"Playing ({idx + 1} / {_files.Count})  ·  {Path.GetExtension(path).TrimStart('.').ToUpperInvariant()}";
        _trackList.SelectedIndex = idx;
    }

    private void TogglePlay()
    {
        if (_currentIdx < 0)
        {
            if (_files.Count > 0) PlayIndex(Math.Max(0, _trackList.SelectedIndex));
            return;
        }
        if (_isPlaying)
        {
            mciSendString("pause bounze", null, 0, IntPtr.Zero);
            _isPlaying = false;
            _playBtn.Text = "Play";
        }
        else
        {
            mciSendString("resume bounze", null, 0, IntPtr.Zero);
            _isPlaying = true;
            _playBtn.Text = "Pause";
        }
    }

    private void StopAudio()
    {
        mciSendString("stop bounze", null, 0, IntPtr.Zero);
        mciSendString("close bounze", null, 0, IntPtr.Zero);
        _isPlaying = false;
        _playBtn.Text = "Play";
    }

    private static void OpenUrl(string url)
    {
        try { Process.Start(new ProcessStartInfo(url) { UseShellExecute = true }); } catch { }
    }
}
