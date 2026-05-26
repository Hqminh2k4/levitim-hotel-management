# Cau hinh Gemini chatbot

Chatbot trong app goi Gemini API truc tiep tu JavaFX. Khong can cai Ollama hay model local.

## Cau hinh .env

Them cac dong sau vao file `.env` o thu muc goc project:

```env
gemini.api.key=YOUR_GEMINI_API_KEY
gemini.model=gemini-2.5-flash-lite
gemini.timeout.seconds=45
```

Co the doi model:

```env
gemini.model=gemini-2.5-flash
```

## Ghi chu bao mat

- Khong commit API key that len git.
- Neu dong goi san pham that, nen can nhac backend trung gian de giu API key.
- Voi bao cao/mon hoc, dat key trong `.env` la cach nhanh va de demo nhat.

## Cach hoat dong

- Nguoi dung bam menu `Chatbot`.
- App gui cau hoi den Gemini API.
- Prompt he thong gioi han bot thanh tro ly huong dan su dung LeViTiM Hotel.
- Bot doc them tai lieu noi bo neu co:
  - `docs/booking-business-rules.md`
  - cac file `.md` trong `docs/ai-help/`

## Model mac dinh

`gemini-2.5-flash-lite` duoc dung lam mac dinh vi nhe, nhanh va hop cho chatbot huong dan thao tac.
