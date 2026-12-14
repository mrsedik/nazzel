using System;
using System.Diagnostics;
using System.Drawing;
using System.IO;
using System.Linq;
using System.Threading;
using System.Threading.Tasks;
using System.Windows.Forms;

namespace Hammel
{
    public class MainForm : Form
    {
        private readonly TextBox txtLink = new TextBox();
        private readonly Button btnPaste = new Button();
        private readonly Button btnAnalyze = new Button();
        private readonly PictureBox picThumb = new PictureBox();
        private readonly Label lblTitle = new Label();
        private readonly Label lblMeta = new Label();
        private readonly ListView lvFormats = new ListView();
        private readonly Button btnDownload = new Button();
        private readonly Label lblStatus = new Label();
        private readonly FlowLayoutPanel panelDownloads = new FlowLayoutPanel();
        private readonly TextBox txtFolder = new TextBox();
        private readonly CheckBox chkOpenFolder = new CheckBox();
        private readonly Label lblEngine = new Label();

        private MediaInfo _info;
        private string _settingsPath;

        public MainForm()
        {
            Text = "حمّل — تحميل فيديوهات من أي لينك";
            Width = 940;
            Height = 640;
            MinimumSize = new Size(760, 520);
            StartPosition = FormStartPosition.CenterScreen;
            RightToLeft = RightToLeft.Yes;
            RightToLeftLayout = true;
            Font = new Font("Segoe UI", 10f);
            BackColor = Color.FromArgb(248, 250, 252);

            _settingsPath = Path.Combine(Engine.DataDir, "settings.ini");
            Directory.CreateDirectory(Engine.DataDir);

            var tabs = new TabControl { Dock = DockStyle.Fill, RightToLeftLayout = true };
            tabs.TabPages.Add(BuildDownloadTab());
            tabs.TabPages.Add(BuildDownloadsTab());
            tabs.TabPages.Add(BuildSettingsTab());
            Controls.Add(tabs);

            LoadSettings();
            UpdateEngineLabel();
        }

        private TabPage BuildDownloadTab()
        {
            var page = new TabPage("تحميل جديد") { BackColor = Color.FromArgb(248, 250, 252) };

            var lblLink = new Label { Text = "اللينك", Left = 20, Top = 22, Width = 60, AutoSize = true };
            txtLink.Left = 85;
            txtLink.Top = 18;
            txtLink.Width = 600;
            txtLink.Anchor = AnchorStyles.Top | AnchorStyles.Left | AnchorStyles.Right;
            txtLink.Font = new Font("Segoe UI", 11f);

            btnPaste.Text = "لصق";
            btnPaste.Left = 700;
            btnPaste.Top = 16;
            btnPaste.Width = 90;
            btnPaste.Height = 32;
            btnPaste.Anchor = AnchorStyles.Top | AnchorStyles.Right;
            btnPaste.Click += (s, e) =>
            {
                if (Clipboard.ContainsText()) txtLink.Text = Clipboard.GetText().Trim();
            };

            btnAnalyze.Text = "تحليل اللينك";
            btnAnalyze.Left = 800;
            btnAnalyze.Top = 16;
            btnAnalyze.Width = 110;
            btnAnalyze.Height = 32;
            btnAnalyze.Anchor = AnchorStyles.Top | AnchorStyles.Right;
            btnAnalyze.Click += async (s, e) => await AnalyzeAsync();

            picThumb.Left = 780;
            picThumb.Top = 62;
            picThumb.Width = 130;
            picThumb.Height = 74;
            picThumb.SizeMode = PictureBoxSizeMode.Zoom;
            picThumb.BorderStyle = BorderStyle.FixedSingle;
            picThumb.Anchor = AnchorStyles.Top | AnchorStyles.Right;
            picThumb.Visible = false;

            lblTitle.Left = 20;
            lblTitle.Top = 64;
            lblTitle.Width = 740;
            lblTitle.Height = 44;
            lblTitle.Font = new Font("Segoe UI", 11f, FontStyle.Bold);
            lblTitle.Anchor = AnchorStyles.Top | AnchorStyles.Left | AnchorStyles.Right;

            lblMeta.Left = 20;
            lblMeta.Top = 108;
            lblMeta.Width = 740;
            lblMeta.Height = 24;
            lblMeta.ForeColor = Color.DimGray;
            lblMeta.Anchor = AnchorStyles.Top | AnchorStyles.Left | AnchorStyles.Right;

            lvFormats.Left = 20;
            lvFormats.Top = 140;
            lvFormats.Width = 740;
            lvFormats.Height = 300;
            lvFormats.View = View.Details;
            lvFormats.FullRowSelect = true;
            lvFormats.MultiSelect = false;
            lvFormats.HideSelection = false;
            lvFormats.Columns.Add("الجودة", 420);
            lvFormats.Columns.Add("الصيغة", 120);
            lvFormats.Anchor = AnchorStyles.Top | AnchorStyles.Left | AnchorStyles.Right | AnchorStyles.Bottom;
            lvFormats.RightToLeftLayout = true;
            lvFormats.DoubleClick += (s, e) => StartSelectedDownload();

            btnDownload.Text = "تحميل المحدد";
            btnDownload.Left = 20;
            btnDownload.Top = 452;
            btnDownload.Width = 180;
            btnDownload.Height = 38;
            btnDownload.Anchor = AnchorStyles.Bottom | AnchorStyles.Left;
            btnDownload.Click += (s, e) => StartSelectedDownload();

            lblStatus.Left = 215;
            lblStatus.Top = 462;
            lblStatus.Width = 545;
            lblStatus.Height = 24;
            lblStatus.ForeColor = Color.DimGray;
            lblStatus.Anchor = AnchorStyles.Bottom | AnchorStyles.Left | AnchorStyles.Right;

            page.Controls.AddRange(new Control[] { lblLink, txtLink, btnPaste, btnAnalyze, picThumb, lblTitle, lblMeta, lvFormats, btnDownload, lblStatus });
            return page;
        }

        private TabPage BuildDownloadsTab()
        {
            var page = new TabPage("التحميلات") { BackColor = Color.FromArgb(248, 250, 252) };
            panelDownloads.Dock = DockStyle.Fill;
            panelDownloads.AutoScroll = true;
            panelDownloads.FlowDirection = FlowDirection.TopDown;
            panelDownloads.WrapContents = false;
            panelDownloads.Padding = new Padding(8);
            page.Controls.Add(panelDownloads);
            return page;
        }

        private TabPage BuildSettingsTab()
        {
            var page = new TabPage("الإعدادات") { BackColor = Color.FromArgb(248, 250, 252) };

            var lbl = new Label { Text = "مكان الحفظ", Left = 24, Top = 26, Width = 100, AutoSize = true };
            txtFolder.Left = 130;
            txtFolder.Top = 22;
            txtFolder.Width = 560;
            txtFolder.Anchor = AnchorStyles.Top | AnchorStyles.Left | AnchorStyles.Right;

            var btnBrowse = new Button { Text = "اختيار مجلد", Left = 700, Top = 20, Width = 130, Height = 30, Anchor = AnchorStyles.Top | AnchorStyles.Right };
            btnBrowse.Click += (s, e) =>
            {
                using (var dlg = new FolderBrowserDialog())
                {
                    if (dlg.ShowDialog() == DialogResult.OK)
                    {
                        txtFolder.Text = dlg.SelectedPath;
                        SaveSettings();
                    }
                }
            };

            chkOpenFolder.Text = "افتح المجلد بعد ما التحميل يخلص";
            chkOpenFolder.Left = 24;
            chkOpenFolder.Top = 70;
            chkOpenFolder.Width = 380;
            chkOpenFolder.CheckedChanged += (s, e) => SaveSettings();

            var btnUpdate = new Button { Text = "تحديث المحرك", Left = 24, Top = 110, Width = 160, Height = 34 };
            btnUpdate.Click += (s, e) =>
            {
                try
                {
                    var outp = Engine.UpdateEngine(null);
                    lblEngine.Text = "آخر تحديث: " + (string.IsNullOrWhiteSpace(outp) ? "تم" : outp.Split('\n').Last().Trim());
                }
                catch (Exception ex)
                {
                    MessageBox.Show("التحديث فشل: " + ex.Message, "حمّل");
                }
            };

            lblEngine.Left = 200;
            lblEngine.Top = 118;
            lblEngine.Width = 620;
            lblEngine.Height = 24;
            lblEngine.ForeColor = Color.DimGray;

            var about = new Label
            {
                Left = 24,
                Top = 165,
                Width = 800,
                Height = 160,
                Text = "حمّل — نسخة ويندوز\r\n\r\nبيشتغل بمحرك yt-dlp + ffmpeg المدمجين. بيحمّل من أكتر من 1800 موقع،" +
                       " بس مش من أي حاجة ورا DRM أو اشتراك مدفوع.\r\n\r\nالكود مفتوح: github.com/mrsedik/nazzel",
                Anchor = AnchorStyles.Top | AnchorStyles.Left | AnchorStyles.Right
            };

            page.Controls.AddRange(new Control[] { lbl, txtFolder, btnBrowse, chkOpenFolder, btnUpdate, lblEngine, about });
            return page;
        }

        private void UpdateEngineLabel()
        {
            lblEngine.Text = File.Exists(Engine.YtDlpPath) ? "المحرك جاهز" : "المحرك هيتجهز أول تحميل";
        }

        private async Task AnalyzeAsync()
        {
            var url = txtLink.Text.Trim();
            if (url.Length == 0) return;
            btnAnalyze.Enabled = false;
            lblStatus.Text = "بيحلّل...";
            lvFormats.Items.Clear();
            try
            {
                var info = await Task.Run(() => Engine.Analyze(url, null));
                _info = info;
                lblTitle.Text = info.Title;
                lblMeta.Text = (info.Uploader ?? "") + (info.Duration > 0 ? "  •  " + TimeSpan.FromSeconds(info.Duration).ToString(@"mm\:ss") : "");
                lvFormats.Items.Clear();
                foreach (var f in info.Formats)
                {
                    var item = new ListViewItem(f.Label);
                    item.SubItems.Add(f.Ext.ToUpper());
                    item.Tag = f;
                    lvFormats.Items.Add(item);
                }
                if (lvFormats.Items.Count > 0) lvFormats.Items[0].Selected = true;
                lblStatus.Text = "اختار الجودة واضغط تحميل.";
                LoadThumb(info.Thumbnail);
            }
            catch (Exception ex)
            {
                lblStatus.Text = "فشل التحليل.";
                MessageBox.Show(ex.Message, "حمّل", MessageBoxButtons.OK, MessageBoxIcon.Warning);
            }
            finally
            {
                btnAnalyze.Enabled = true;
            }
        }

        private void LoadThumb(string url)
        {
            picThumb.Visible = false;
            if (string.IsNullOrEmpty(url)) return;
            Task.Run(() =>
            {
                try
                {
                    using (var wc = new System.Net.WebClient())
                    {
                        var bytes = wc.DownloadData(url);
                        using (var ms = new MemoryStream(bytes))
                        {
                            var img = Image.FromStream(ms);
                            Invoke(new Action(() =>
                            {
                                picThumb.Image = img;
                                picThumb.Visible = true;
                            }));
                        }
                    }
                }
                catch { }
            });
        }

        private void StartSelectedDownload()
        {
            if (_info == null || lvFormats.SelectedItems.Count == 0) return;
            var fmt = lvFormats.SelectedItems[0].Tag as FormatItem;
            if (fmt == null) return;

            var outDir = txtFolder.Text;
            if (string.IsNullOrWhiteSpace(outDir)) outDir = DefaultFolder();

            var row = new DownloadRow(_info.Title, fmt.Label);
            panelDownloads.Controls.Add(row);
            row.Width = Math.Max(600, panelDownloads.ClientSize.Width - 40);
            lblStatus.Text = "بدأ التحميل: " + _info.Title;

            var url = _info.Url;
            Task.Run(() =>
            {
                try
                {
                    var file = Engine.Download(url, fmt.Selector, fmt.Audio, outDir, (p, s) =>
                    {
                        try
                        {
                            Invoke(new Action(() => row.SetProgress(p, s)));
                        }
                        catch { }
                    }, row.Token);
                    Invoke(new Action(() =>
                    {
                        row.Complete(file);
                        lblStatus.Text = "خلص: " + Path.GetFileName(file);
                        if (chkOpenFolder.Checked)
                        {
                            try { Process.Start("explorer.exe", "/select,\"" + file + "\""); } catch { }
                        }
                    }));
                }
                catch (Exception ex)
                {
                    Invoke(new Action(() => row.Fail(ex is OperationCanceledException ? "اتلغى" : ex.Message)));
                }
            });
        }

        private string DefaultFolder()
        {
            var dir = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.UserProfile), "Downloads", "Hammel");
            Directory.CreateDirectory(dir);
            return dir;
        }

        private void LoadSettings()
        {
            txtFolder.Text = DefaultFolder();
            if (File.Exists(_settingsPath))
            {
                foreach (var line in File.ReadAllLines(_settingsPath))
                {
                    var parts = line.Split(new[] { '=' }, 2);
                    if (parts.Length != 2) continue;
                    if (parts[0] == "folder" && Directory.Exists(parts[1])) txtFolder.Text = parts[1];
                    if (parts[0] == "open") chkOpenFolder.Checked = parts[1] == "1";
                }
            }
        }

        private void SaveSettings()
        {
            try
            {
                File.WriteAllLines(_settingsPath, new[]
                {
                    "folder=" + txtFolder.Text,
                    "open=" + (chkOpenFolder.Checked ? "1" : "0")
                });
            }
            catch { }
        }
    }

    public class DownloadRow : UserControl
    {
        private readonly Label lblTitle = new Label();
        private readonly Label lblStatus = new Label();
        private readonly ProgressBar bar = new ProgressBar();
        private readonly Button btnCancel = new Button();
        private readonly Button btnOpen = new Button();
        private readonly CancellationTokenSource _cts = new CancellationTokenSource();
        private string _file;

        public CancellationToken Token { get { return _cts.Token; } }

        public DownloadRow(string title, string quality)
        {
            Height = 92;
            Width = 780;
            BackColor = Color.White;
            BorderStyle = BorderStyle.FixedSingle;
            RightToLeft = RightToLeft.Yes;
            Margin = new Padding(4, 4, 4, 8);

            lblTitle.Text = title + "  (" + quality + ")";
            lblTitle.Left = 12;
            lblTitle.Top = 10;
            lblTitle.Width = 620;
            lblTitle.Height = 22;
            lblTitle.Font = new Font("Segoe UI", 10f, FontStyle.Bold);
            lblTitle.AutoEllipsis = true;
            lblTitle.Anchor = AnchorStyles.Top | AnchorStyles.Left | AnchorStyles.Right;

            bar.Left = 12;
            bar.Top = 38;
            bar.Width = 620;
            bar.Height = 18;
            bar.Anchor = AnchorStyles.Top | AnchorStyles.Left | AnchorStyles.Right;

            lblStatus.Text = "في الانتظار";
            lblStatus.Left = 12;
            lblStatus.Top = 60;
            lblStatus.Width = 620;
            lblStatus.Height = 22;
            lblStatus.ForeColor = Color.DimGray;
            lblStatus.Anchor = AnchorStyles.Top | AnchorStyles.Left | AnchorStyles.Right;

            btnCancel.Text = "إلغاء";
            btnCancel.Left = 650;
            btnCancel.Top = 34;
            btnCancel.Width = 110;
            btnCancel.Height = 30;
            btnCancel.Anchor = AnchorStyles.Top | AnchorStyles.Right;
            btnCancel.Click += (s, e) => _cts.Cancel();

            btnOpen.Text = "فتح";
            btnOpen.Left = 650;
            btnOpen.Top = 34;
            btnOpen.Width = 110;
            btnOpen.Height = 30;
            btnOpen.Visible = false;
            btnOpen.Anchor = AnchorStyles.Top | AnchorStyles.Right;
            btnOpen.Click += (s, e) =>
            {
                if (_file != null)
                {
                    try { Process.Start("explorer.exe", "/select,\"" + _file + "\""); } catch { }
                }
            };

            Controls.AddRange(new Control[] { lblTitle, bar, lblStatus, btnCancel, btnOpen });
        }

        public void SetProgress(double pct, string speed)
        {
            bar.Value = Math.Max(0, Math.Min(100, (int)pct));
            lblStatus.Text = pct.ToString("0") + "%" + (string.IsNullOrEmpty(speed) ? "" : "  •  " + speed);
        }

        public void Complete(string file)
        {
            _file = file;
            bar.Value = 100;
            lblStatus.Text = "خلص: " + Path.GetFileName(file);
            btnCancel.Visible = false;
            btnOpen.Visible = true;
        }

        public void Fail(string message)
        {
            lblStatus.Text = "فشل: " + message;
            btnCancel.Visible = false;
        }
    }
}
