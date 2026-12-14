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
        private readonly string _settingsPath;

        public MainForm()
        {
            Text = "حمّل — تحميل فيديوهات من أي لينك";
            Width = 940;
            Height = 660;
            MinimumSize = new Size(760, 540);
            StartPosition = FormStartPosition.CenterScreen;
            RightToLeft = RightToLeft.Yes;
            RightToLeftLayout = true;
            Font = new Font("Segoe UI", 10f);
            BackColor = Color.FromArgb(248, 250, 252);
            Padding = new Padding(10);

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
            var page = new TabPage("تحميل جديد") { BackColor = Color.FromArgb(248, 250, 252), Padding = new Padding(8) };

            // ---- top row: link + buttons
            var top = new TableLayoutPanel
            {
                Dock = DockStyle.Top,
                Height = 44,
                ColumnCount = 3,
                RowCount = 1
            };
            top.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 100f));
            top.ColumnStyles.Add(new ColumnStyle(SizeType.Absolute, 96f));
            top.ColumnStyles.Add(new ColumnStyle(SizeType.Absolute, 132f));

            txtLink.Dock = DockStyle.Fill;
            txtLink.Font = new Font("Segoe UI", 11f);
            txtLink.Margin = new Padding(0, 6, 0, 6);

            btnPaste.Text = "لصق";
            btnPaste.Dock = DockStyle.Fill;
            btnPaste.Margin = new Padding(6, 6, 0, 6);
            btnPaste.Click += (s, e) =>
            {
                if (Clipboard.ContainsText()) txtLink.Text = Clipboard.GetText().Trim();
            };

            btnAnalyze.Text = "تحليل اللينك";
            btnAnalyze.Dock = DockStyle.Fill;
            btnAnalyze.Margin = new Padding(6, 6, 0, 6);
            btnAnalyze.Click += async (s, e) => await AnalyzeAsync();

            top.Controls.Add(txtLink, 0, 0);
            top.Controls.Add(btnPaste, 1, 0);
            top.Controls.Add(btnAnalyze, 2, 0);

            // ---- info row: thumbnail + title
            var info = new Panel { Dock = DockStyle.Top, Height = 96, Padding = new Padding(0, 8, 0, 4) };

            picThumb.Dock = DockStyle.Right;
            picThumb.Width = 140;
            picThumb.SizeMode = PictureBoxSizeMode.Zoom;
            picThumb.BorderStyle = BorderStyle.FixedSingle;
            picThumb.Visible = false;

            var textPanel = new Panel { Dock = DockStyle.Fill, Padding = new Padding(0, 4, 8, 0) };
            lblTitle.Dock = DockStyle.Top;
            lblTitle.Height = 46;
            lblTitle.Font = new Font("Segoe UI", 12f, FontStyle.Bold);
            lblTitle.AutoEllipsis = true;
            lblMeta.Dock = DockStyle.Top;
            lblMeta.Height = 26;
            lblMeta.ForeColor = Color.DimGray;
            textPanel.Controls.Add(lblMeta);
            textPanel.Controls.Add(lblTitle);

            info.Controls.Add(textPanel);
            info.Controls.Add(picThumb);

            // ---- bottom: download button + status
            var bottom = new Panel { Dock = DockStyle.Bottom, Height = 54, Padding = new Padding(0, 8, 0, 0) };
            btnDownload.Text = "تحميل المحدد";
            btnDownload.Dock = DockStyle.Left;
            btnDownload.Width = 190;
            btnDownload.Height = 40;
            btnDownload.Click += (s, e) => StartSelectedDownload();

            lblStatus.Dock = DockStyle.Fill;
            lblStatus.TextAlign = ContentAlignment.MiddleRight;
            lblStatus.ForeColor = Color.DimGray;
            lblStatus.Text = "الصق لينك واضغط تحليل.";

            bottom.Controls.Add(lblStatus);
            bottom.Controls.Add(btnDownload);

            // ---- formats list fills the rest
            lvFormats.Dock = DockStyle.Fill;
            lvFormats.View = View.Details;
            lvFormats.FullRowSelect = true;
            lvFormats.MultiSelect = false;
            lvFormats.HideSelection = false;
            lvFormats.Columns.Add("الجودة", 480);
            lvFormats.Columns.Add("الصيغة", 120);
            lvFormats.RightToLeftLayout = true;
            lvFormats.DoubleClick += (s, e) => StartSelectedDownload();

            page.Controls.Add(lvFormats);
            page.Controls.Add(bottom);
            page.Controls.Add(info);
            page.Controls.Add(top);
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
            var page = new TabPage("الإعدادات") { BackColor = Color.FromArgb(248, 250, 252), Padding = new Padding(16) };

            var lbl = new Label { Text = "مكان الحفظ", Dock = DockStyle.Top, Height = 26 };
            txtFolder.Dock = DockStyle.Top;
            txtFolder.Height = 30;

            var browseRow = new Panel { Dock = DockStyle.Top, Height = 42, Padding = new Padding(0, 6, 0, 0) };
            var btnBrowse = new Button { Text = "اختيار مجلد", Dock = DockStyle.Left, Width = 150 };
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
            browseRow.Controls.Add(btnBrowse);

            chkOpenFolder.Text = "افتح المجلد بعد ما التحميل يخلص";
            chkOpenFolder.Dock = DockStyle.Top;
            chkOpenFolder.Height = 34;
            chkOpenFolder.CheckedChanged += (s, e) => SaveSettings();

            var engineRow = new Panel { Dock = DockStyle.Top, Height = 46, Padding = new Padding(0, 8, 0, 0) };
            var btnUpdate = new Button { Text = "تحديث المحرك", Dock = DockStyle.Left, Width = 160, Height = 32 };
            btnUpdate.Click += (s, e) =>
            {
                try
                {
                    var outp = Engine.UpdateEngine(null);
                    lblEngine.Text = "المحرك: " + (string.IsNullOrWhiteSpace(outp) ? "تم التحديث" : outp.Split('\n').Last().Trim());
                }
                catch (Exception ex)
                {
                    MessageBox.Show("التحديث فشل: " + ex.Message, "حمّل");
                }
            };
            lblEngine.Dock = DockStyle.Fill;
            lblEngine.TextAlign = ContentAlignment.MiddleRight;
            lblEngine.ForeColor = Color.DimGray;
            lblEngine.Text = "المحرك جاهز";
            engineRow.Controls.Add(lblEngine);
            engineRow.Controls.Add(btnUpdate);

            var about = new Label
            {
                Dock = DockStyle.Fill,
                Text = "حمّل — نسخة ويندوز\r\n\r\nبيشتغل بمحرك yt-dlp + ffmpeg المدمجين، وبيحمّل من أكتر من 1800 موقع،" +
                       " بس مش من أي حاجة ورا DRM أو اشتراك مدفوع.\r\n\r\nالكود مفتوح: github.com/mrsedik/nazzel"
            };

            page.Controls.Add(about);
            page.Controls.Add(engineRow);
            page.Controls.Add(chkOpenFolder);
            page.Controls.Add(browseRow);
            page.Controls.Add(txtFolder);
            page.Controls.Add(lbl);
            return page;
        }

        private void UpdateEngineLabel()
        {
            lblEngine.Text = File.Exists(Engine.YtDlpPath) ? "المحرك جاهز" : "المحرك هيتجهز أول تشغيل";
        }

        public void LoadUrlAndAnalyzeSync(string url)
        {
            txtLink.Text = url;
            try
            {
                ApplyInfo(Engine.Analyze(url, null));
            }
            catch (Exception ex)
            {
                lblStatus.Text = "فشل التحليل: " + ex.Message;
            }
        }

        private void ApplyInfo(MediaInfo info)
        {
            _info = info;
            lblTitle.Text = info.Title;
            lblMeta.Text = (info.Uploader ?? "") +
                           (info.Duration > 0 ? "  |  " + TimeSpan.FromSeconds(info.Duration).ToString(@"mm\:ss") : "");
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
                lblMeta.Text = (info.Uploader ?? "") +
                               (info.Duration > 0 ? "  •  " + TimeSpan.FromSeconds(info.Duration).ToString(@"mm\:ss") : "");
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
                        try { Invoke(new Action(() => row.SetProgress(p, s))); } catch { }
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
            Height = 96;
            Width = 800;
            BackColor = Color.White;
            BorderStyle = BorderStyle.FixedSingle;
            RightToLeft = RightToLeft.Yes;
            Margin = new Padding(4, 4, 4, 8);

            lblTitle.Text = title + "  (" + quality + ")";
            lblTitle.Dock = DockStyle.Top;
            lblTitle.Height = 24;
            lblTitle.Font = new Font("Segoe UI", 10f, FontStyle.Bold);
            lblTitle.AutoEllipsis = true;

            var barRow = new Panel { Dock = DockStyle.Top, Height = 28, Padding = new Padding(0, 4, 0, 0) };
            bar.Dock = DockStyle.Fill;
            bar.Height = 18;
            barRow.Controls.Add(bar);

            lblStatus.Dock = DockStyle.Top;
            lblStatus.Height = 22;
            lblStatus.ForeColor = Color.DimGray;
            lblStatus.Text = "في الانتظار";

            var btnRow = new Panel { Dock = DockStyle.Bottom, Height = 34 };
            btnCancel.Text = "إلغاء";
            btnCancel.Dock = DockStyle.Left;
            btnCancel.Width = 100;
            btnCancel.Click += (s, e) => _cts.Cancel();

            btnOpen.Text = "فتح المجلد";
            btnOpen.Dock = DockStyle.Left;
            btnOpen.Width = 120;
            btnOpen.Visible = false;
            btnOpen.Click += (s, e) =>
            {
                if (_file != null)
                {
                    try { Process.Start("explorer.exe", "/select,\"" + _file + "\""); } catch { }
                }
            };
            btnRow.Controls.Add(btnCancel);
            btnRow.Controls.Add(btnOpen);

            Controls.Add(btnRow);
            Controls.Add(lblStatus);
            Controls.Add(barRow);
            Controls.Add(lblTitle);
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
