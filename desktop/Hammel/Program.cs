using System;
using System.IO;
using System.Linq;
using System.Runtime.InteropServices;
using System.Threading;
using System.Windows.Forms;

namespace Hammel
{
    static class Program
    {
        [DllImport("kernel32.dll")]
        private static extern bool AttachConsole(int dwProcessId);

        private const int ATTACH_PARENT_PROCESS = -1;

        [STAThread]
        static int Main(string[] args)
        {
            Application.EnableVisualStyles();
            Application.SetCompatibleTextRenderingDefault(false);

            if (args.Any(a => a == "--cli"))
            {
                AttachConsole(ATTACH_PARENT_PROCESS);
                return RunCli(args);
            }

            if (args.Any(a => a == "--screenshot"))
            {
                var i = Array.IndexOf(args, "--screenshot");
                var path = i + 1 < args.Length ? args[i + 1] : "shot.png";
                return RunScreenshot(path, args);
            }

            try
            {
                Engine.EnsureBinaries(null);
            }
            catch (Exception ex)
            {
                MessageBox.Show("مش قادر أجهز المحرك: " + ex.Message, "حمّل",
                    MessageBoxButtons.OK, MessageBoxIcon.Error);
            }

            Application.Run(new MainForm());
            return 0;
        }

        private static int RunCli(string[] args)
        {
            string url = GetArg(args, "--url");
            string outDir = GetArg(args, "--out");
            string format = GetArg(args, "--format");
            if (string.IsNullOrEmpty(url))
            {
                Console.Error.WriteLine("missing --url");
                return 2;
            }
            if (string.IsNullOrEmpty(outDir))
                outDir = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.MyVideos), "Hammel");

            try
            {
                Engine.EnsureBinaries(s => Console.WriteLine(s));
                var info = Engine.Analyze(url, s => Console.WriteLine(s));
                Console.WriteLine("TITLE: " + info.Title);
                Console.WriteLine("FORMATS: " + info.Formats.Count);
                var selector = string.IsNullOrEmpty(format) ? "bestvideo+bestaudio/best" : format;
                var file = Engine.Download(url, selector, false, outDir, (p, s) =>
                {
                    if (p >= 0) Console.WriteLine("PROGRESS " + p.ToString("0.0"));
                    if (!string.IsNullOrEmpty(s)) Console.WriteLine(s);
                }, CancellationToken.None);
                Console.WriteLine("SAVED: " + file);
                var fi = new FileInfo(file);
                Console.WriteLine("SIZE: " + fi.Length);
                return fi.Length > 1000 ? 0 : 3;
            }
            catch (Exception ex)
            {
                Console.Error.WriteLine("ERROR: " + ex.Message);
                return 1;
            }
        }

        private static int RunScreenshot(string path, string[] args)
        {
            try { Engine.EnsureBinaries(null); } catch { }
            var form = new MainForm();
            form.Show();
            Pump(1500);
            var url = GetArg(args, "--url");
            if (!string.IsNullOrEmpty(url))
            {
                form.LoadUrlAndAnalyzeSync(url);
                Pump(2500);
            }
            using (var bmp = new System.Drawing.Bitmap(form.Width, form.Height))
            {
                form.DrawToBitmap(bmp, new System.Drawing.Rectangle(0, 0, form.Width, form.Height));
                bmp.Save(path, System.Drawing.Imaging.ImageFormat.Png);
            }
            form.Close();
            return 0;
        }

        private static void Pump(int ms)
        {
            var until = Environment.TickCount + ms;
            while (Environment.TickCount < until)
            {
                Application.DoEvents();
                Thread.Sleep(30);
            }
        }

        private static string GetArg(string[] args, string name)
        {
            var i = Array.IndexOf(args, name);
            return i >= 0 && i + 1 < args.Length ? args[i + 1] : null;
        }
    }
}
