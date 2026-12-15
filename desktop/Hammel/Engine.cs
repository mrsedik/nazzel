using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.IO;
using System.Linq;
using System.Reflection;
using System.Text.RegularExpressions;
using System.Threading;
using System.Web.Script.Serialization;

namespace Hammel
{
    public class FormatItem
    {
        public string Label { get; set; }
        public string Ext { get; set; }
        public string Selector { get; set; }
        public bool Audio { get; set; }
        public override string ToString() { return Label; }
    }

    public class MediaInfo
    {
        public string Url { get; set; }
        public string Title { get; set; }
        public string Uploader { get; set; }
        public string Thumbnail { get; set; }
        public int Duration { get; set; }
        public List<FormatItem> Formats { get; set; }

        public MediaInfo() { Formats = new List<FormatItem>(); }
    }

    public static class Engine
    {
        public static string DataDir
        {
            get { return Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "Hammel"); }
        }

        public static string AppDir
        {
            get { return Path.GetDirectoryName(Assembly.GetExecutingAssembly().Location); }
        }

        public static string BinDir
        {
            get
            {
                var local = Path.Combine(AppDir, "bin");
                if (File.Exists(Path.Combine(local, "yt-dlp.exe"))) return local;
                var fallback = Path.Combine(DataDir, "bin");
                if (File.Exists(Path.Combine(fallback, "yt-dlp.exe"))) return fallback;
                return local;
            }
        }
        public static string YtDlpPath { get { return Path.Combine(BinDir, "yt-dlp.exe"); } }
        public static string FfmpegPath { get { return Path.Combine(BinDir, "ffmpeg.exe"); } }

        public static void EnsureBinaries(Action<string> log)
        {
            if (File.Exists(YtDlpPath)) return;
            // last resort: binaries embedded in older builds
            try
            {
                Directory.CreateDirectory(BinDir);
                ExtractIfMissing("yt-dlp.exe", YtDlpPath, log);
            }
            catch
            {
                throw new Exception("مجلد bin مش موجود جانب البرنامج. فك ضغط الـZIP كامل (مش البرنامج لوحده) وشغّله تاني.");
            }
        }

        private static void ExtractIfMissing(string resourceSuffix, string target, Action<string> log)
        {
            if (File.Exists(target) && new FileInfo(target).Length > 1024) return;
            var asm = Assembly.GetExecutingAssembly();
            var name = asm.GetManifestResourceNames().FirstOrDefault(n => n.EndsWith(resourceSuffix, StringComparison.OrdinalIgnoreCase));
            if (name == null) throw new FileNotFoundException("المحرك مش مدمج في الملف: " + resourceSuffix);
            if (log != null) log("بيستخرج " + resourceSuffix + " ...");
            using (var s = asm.GetManifestResourceStream(name))
            using (var f = File.Create(target))
            {
                s.CopyTo(f);
            }
        }

        private static ProcessStartInfo StartInfo(string exe, string args)
        {
            return new ProcessStartInfo(exe, args)
            {
                UseShellExecute = false,
                CreateNoWindow = true,
                RedirectStandardOutput = true,
                RedirectStandardError = true,
                StandardOutputEncoding = System.Text.Encoding.UTF8,
                StandardErrorEncoding = System.Text.Encoding.UTF8,
                WorkingDirectory = BinDir
            };
        }

        public static MediaInfo Analyze(string url, Action<string> log)
        {
            EnsureBinaries(log);
            var psi = StartInfo(YtDlpPath, "-J --no-playlist --no-warnings --no-check-certificates \"" + url + "\"");
            using (var p = Process.Start(psi))
            {
                var stdout = p.StandardOutput.ReadToEnd();
                var stderr = p.StandardError.ReadToEnd();
                p.WaitForExit();
                if (p.ExitCode != 0 || string.IsNullOrWhiteSpace(stdout))
                {
                    throw new Exception(CleanError(stderr));
                }
                return Parse(stdout, url);
            }
        }

        private static string CleanError(string stderr)
        {
            if (string.IsNullOrWhiteSpace(stderr)) return "التحليل فشل.";
            var lines = stderr.Split('\n')
                .Select(l => l.Trim())
                .Where(l => l.Length > 0 && !l.StartsWith("WARNING"))
                .ToList();
            var err = lines.FirstOrDefault(l => l.StartsWith("ERROR")) ?? lines.LastOrDefault();
            return err ?? "التحليل فشل.";
        }

        private static MediaInfo Parse(string json, string url)
        {
            var ser = new JavaScriptSerializer();
            ser.MaxJsonLength = int.MaxValue;
            var root = ser.DeserializeObject(json) as Dictionary<string, object>;
            if (root == null) throw new Exception("رد غير متوقع من المحرك.");

            var info = new MediaInfo
            {
                Url = url,
                Title = GetStr(root, "title"),
                Uploader = GetStr(root, "uploader"),
                Thumbnail = GetStr(root, "thumbnail"),
                Duration = GetInt(root, "duration")
            };
            if (string.IsNullOrWhiteSpace(info.Title)) info.Title = "فيديو";

            var heights = new SortedSet<int>();
            bool hasImage = false;

            object formatsObj;
            if (root.TryGetValue("formats", out formatsObj) && formatsObj is object[])
            {
                foreach (var item in (object[])formatsObj)
                {
                    var f = item as Dictionary<string, object>;
                    if (f == null) continue;
                    var vcodec = GetStr(f, "vcodec");
                    var acodec = GetStr(f, "acodec");
                    var height = GetInt(f, "height");
                    if (!string.IsNullOrEmpty(vcodec) && vcodec != "none" && height > 0) heights.Add(height);
                    if (vcodec == "none" && acodec == "none") hasImage = true;
                }
            }

            info.Formats.Add(new FormatItem { Label = "أفضل جودة متاحة", Ext = "mp4", Selector = "bestvideo+bestaudio/best" });
            foreach (var h in heights.Reverse())
            {
                info.Formats.Add(new FormatItem
                {
                    Label = h + "p",
                    Ext = "mp4",
                    Selector = "bestvideo[height<=" + h + "]+bestaudio/best[height<=" + h + "]"
                });
            }
            info.Formats.Add(new FormatItem { Label = "صوت فقط (MP3)", Ext = "mp3", Selector = "bestaudio/best", Audio = true });
            if (hasImage) info.Formats.Add(new FormatItem { Label = "صورة", Ext = "jpg", Selector = "best" });

            return info;
        }

        private static string GetStr(Dictionary<string, object> d, string key)
        {
            object v;
            return d.TryGetValue(key, out v) && v != null ? v.ToString() : null;
        }

        private static int GetInt(Dictionary<string, object> d, string key)
        {
            object v;
            if (!d.TryGetValue(key, out v) || v == null) return 0;
            int i;
            return int.TryParse(v.ToString(), out i) ? i : 0;
        }

        public static string Download(string url, string selector, bool audio, string outDir,
            Action<double, string> progress, CancellationToken token)
        {
            EnsureBinaries(null);
            Directory.CreateDirectory(outDir);
            var template = Path.Combine(outDir, "%(title).120s.%(ext)s");
            var args = "-f \"" + selector + "\" -o \"" + template + "\" --no-playlist --newline --no-mtime --ffmpeg-location \"" + FfmpegPath + "\"";
            if (audio) args += " -x --audio-format mp3";
            args += " \"" + url + "\"";

            var psi = StartInfo(YtDlpPath, args);
            var started = DateTime.UtcNow;

            using (var p = Process.Start(psi))
            {
                var pct = new Regex(@"\[download\]\s+([0-9.]+)%");
                var spd = new Regex(@"at\s+([0-9.]+\s*[KMG]iB/s)");
                p.OutputDataReceived += (s, e) =>
                {
                    if (e.Data == null) return;
                    var m = pct.Match(e.Data);
                    if (m.Success)
                    {
                        double v;
                        if (double.TryParse(m.Groups[1].Value, System.Globalization.NumberStyles.Float,
                            System.Globalization.CultureInfo.InvariantCulture, out v))
                        {
                            var sm = spd.Match(e.Data);
                            progress(v, sm.Success ? sm.Groups[1].Value : null);
                        }
                    }
                    else if (e.Data.Contains("[Merger]") || e.Data.Contains("[ExtractAudio]"))
                    {
                        progress(100, "بيدمج الملفات...");
                    }
                };
                p.ErrorDataReceived += (s, e) => { };
                p.BeginOutputReadLine();
                p.BeginErrorReadLine();

                while (!p.HasExited)
                {
                    if (token.IsCancellationRequested)
                    {
                        try { p.Kill(); } catch { }
                        throw new OperationCanceledException();
                    }
                    Thread.Sleep(200);
                }
                p.WaitForExit();
                if (p.ExitCode != 0) throw new Exception("التحميل فشل (كود " + p.ExitCode + ").");

                var file = new DirectoryInfo(outDir).GetFiles()
                    .Where(f => f.LastWriteTimeUtc >= started.AddSeconds(-5))
                    .OrderByDescending(f => f.LastWriteTimeUtc)
                    .FirstOrDefault();
                if (file == null) throw new Exception("الملف مش موجود بعد التحميل.");
                progress(100, "خلص");
                return file.FullName;
            }
        }

        public static string UpdateEngine(Action<string> log)
        {
            EnsureBinaries(log);
            var psi = StartInfo(YtDlpPath, "-U");
            using (var p = Process.Start(psi))
            {
                var outp = p.StandardOutput.ReadToEnd();
                p.WaitForExit();
                return outp.Trim();
            }
        }
    }
}
