import json
import re
from pathlib import Path

PARENT_DELIMITER = "&&&&"
CHILD_DELIMITER = "###"

def format_text_with_delimiters(text, depth):
    """格式化文本，添加分隔符"""
    if not text or not text.strip():
        return ""
    
    text = text.strip()
    # 移除已有的分隔符
    text = text.replace(PARENT_DELIMITER, "")
    text = text.replace(CHILD_DELIMITER, "")
    
    # 根据深度添加子块分隔符
    if depth > 0 and not text.startswith(CHILD_DELIMITER):
        text = add_child_delimiters(text)
    
    return text

def add_child_delimiters(text):
    """在句子间添加子块分隔符"""
    # 按中文和英文句子结束符分割
    sentences = re.split(r'(?<=[。！？.!?])\s*', text)
    result = []
    for sentence in sentences:
        sentence = sentence.strip()
        if sentence:
            result.append(sentence)
    return CHILD_DELIMITER + " " + CHILD_DELIMITER + " ".join(result)

def process_node(node, depth=0):
    """递归处理 JSON 节点"""
    content = []
    
    if isinstance(node, str):
        text = format_text_with_delimiters(node, depth)
        content.append(text)
    elif isinstance(node, dict):
        for key, value in node.items():
            if depth > 0:
                content.append(CHILD_DELIMITER + " " + key + ": ")
            else:
                content.append(key + ": ")
            content.extend(process_node(value, depth + 1))
    elif isinstance(node, list):
        for item in node:
            content.append("- ")
            content.extend(process_node(item, depth + 1))
    elif isinstance(node, (int, float)):
        content.append(str(node))
    elif isinstance(node, bool):
        content.append("是" if node else "否")
    
    return content

def convert_json_to_txt(json_content):
    """将 JSON 转换为 TXT 格式 - 参考 Python 脚本逻辑"""
    data = json.loads(json_content)
    txt_lines = []
    
    if isinstance(data, dict):
        for key, value in data.items():
            if isinstance(value, dict):
                # 获取 text 字段，保持原文
                text_field = value.get('text', '')
                if text_field:
                    # 清理换行符，保持文本连贯
                    cleaned_text = text_field.replace('\n', ' ').strip()
                    txt_lines.append(cleaned_text)
                
                # 获取 tags 字段
                tags_field = value.get('tags', [])
                if tags_field:
                    # 标签间用 ### 分隔
                    tags_line = CHILD_DELIMITER.join(tags_field)
                    # 在 text 和 tags 之间也添加分隔符
                    if text_field:
                        txt_lines.append(CHILD_DELIMITER + tags_line)
                    else:
                        txt_lines.append(tags_line)
                
                # 添加父块分隔符
                txt_lines.append(PARENT_DELIMITER)
                txt_lines.append("")  # 空行
    
    return "\n".join(txt_lines)

def main():
    # 源文件路径
    source_path = Path("d:/work_projects/training/ai_customer_service_WD-C-011/02_code/Ai-Consult/ai_consult_backend/cleaned_documents/0b425b96-7a35-4df2-9883-761b76a953d8_cleaned.json")
    
    print("=" * 60)
    print("开始转换 JSON 到 TXT 格式")
    print("=" * 60)
    print(f"源文件：{source_path}")
    
    # 读取 JSON 文件
    if not source_path.exists():
        print(f"错误：源文件不存在：{source_path}")
        return
    
    with open(source_path, 'r', encoding='utf-8') as f:
        json_content = f.read()
    
    print(f"JSON 文件大小：{len(json_content)} 字符")
    
    # 转换为 TXT
    txt_content = convert_json_to_txt(json_content)
    
    # 保存 TXT 文件到源目录
    dest_path = source_path.with_suffix('.txt')
    with open(dest_path, 'w', encoding='utf-8') as f:
        f.write(txt_content)
    
    print(f"\nTXT 文件已保存到：{dest_path}")
    print("\n" + "=" * 60)
    print("TXT 文件完整内容:")
    print("=" * 60)
    print(txt_content)
    
    # 分块测试
    print("\n" + "=" * 60)
    print("文本分块测试")
    print("=" * 60)
    
    chunks = txt_content.split(PARENT_DELIMITER)
    chunks = [chunk.strip() for chunk in chunks if chunk.strip()]
    
    print(f"分块数量：{len(chunks)}")
    
    for i, chunk in enumerate(chunks):
        print(f"\n--- Chunk {i+1} ---")
        print(f"长度：{len(chunk)} 字符")
        preview = chunk[:300]
        print(preview)
        if len(chunk) > 300:
            print("... (内容已截断)")
    
    print("\n" + "=" * 60)
    print("转换完成！")
    print("=" * 60)

if __name__ == "__main__":
    main()
