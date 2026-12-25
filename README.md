# Personal PDF Editor

A free, local-only PDF editor that runs entirely in your browser. Files are never uploaded to a server.

## Features

- **Visual editor** — click any existing text (Hindi/Devanagari included) and edit it in place, with font, size, and colour auto-detected
- Text, Links, Forms, Images, Sign, Whiteout, Annotate, Shapes, Undo/Redo
- Merge, alternate & mix, split (ranges, size, half, bookmarks, text, every-N), extract, delete, reorder, rotate, flip pages
- Compress/optimise, grayscale, N-up, booklet
- Watermark, page numbers, header/footer, Bates numbering, bookmarks, page labels
- Create and fill form fields, hyperlinks, signatures, sticky notes
- Images to PDF, PDF to images (PNG/JPG/TIFF), extract text and embedded images
- Metadata editing, PDF info, compare two PDFs, attachments, rename by text

## Privacy

Everything is processed locally in the browser tab. No file ever leaves your device.

## Known limits

OCR, Word/Excel/PowerPoint conversion, password protect/unlock, true redaction, deskew, and PDF repair are not included. Edited text is covered and redrawn locally; use the flatten export mode to remove the original text from edited pages.

## Android app

Download the APK from [Releases](https://github.com/lakshmeshwar15183-bit/personal-pdf-editor/releases) and install it (Android 7.0+). The editor is bundled inside the app, so it works fully offline; edited files are saved to your Downloads folder. Source is in [`android/`](android/).

## Run locally

Open `index.html` in any modern browser, or serve the folder:

```bash
npx http-server .
```
